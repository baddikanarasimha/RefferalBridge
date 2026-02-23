package com.referralbridge.service.impl;

import com.referralbridge.dto.request.ReferralRequests.*;
import com.referralbridge.dto.response.ApiResponses.*;
import com.referralbridge.entity.*;
import com.referralbridge.exception.BadRequestException;
import com.referralbridge.exception.ResourceNotFoundException;
import com.referralbridge.exception.UnauthorizedException;
import com.referralbridge.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReferralService {

    private final ReferralRequestRepository referralRequestRepository;
    private final UserRepository userRepository;
    private final EmployeeProfileRepository employeeProfileRepository;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;
    private final ReputationScoreRepository reputationScoreRepository;
    private final EmailService emailService;

    @Transactional
    public ReferralRequestResponse sendReferralRequest(SendReferralRequest request, User jobSeeker) {
        User employee = userRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        if (employee.getRole() != User.Role.EMPLOYEE) {
            throw new BadRequestException("You can only request referrals from employees");
        }

        // Check for duplicate active request
        List<ReferralRequest.Status> activeStatuses = List.of(
                ReferralRequest.Status.PENDING,
                ReferralRequest.Status.ACCEPTED,
                ReferralRequest.Status.REFERRED
        );
        if (referralRequestRepository.existsByJobSeekerAndEmployeeAndTargetCompanyAndStatusIn(
                jobSeeker, employee, request.getTargetCompany(), activeStatuses)) {
            throw new BadRequestException("You already have an active referral request with this employee at " + request.getTargetCompany());
        }

        EmployeeProfile employeeProfile = employeeProfileRepository.findByUser(employee)
                .orElseThrow(() -> new ResourceNotFoundException("Employee has not set up their profile yet"));

        if (!employeeProfile.hasReferralSlotAvailable()) {
            throw new BadRequestException("This employee has reached their monthly referral limit. Please try next month or find another contact.");
        }

        // Compute match score
        JobSeekerProfile jobSeekerProfile = jobSeekerProfileRepository.findByUser(jobSeeker).orElse(null);
        double matchScore = computeQuickMatchScore(jobSeekerProfile, employeeProfile, request.getTargetRole());

        ReferralRequest referralRequest = ReferralRequest.builder()
                .jobSeeker(jobSeeker)
                .employee(employee)
                .targetRole(request.getTargetRole())
                .targetCompany(request.getTargetCompany())
                .jobPostingUrl(request.getJobPostingUrl())
                .message(request.getMessage())
                .matchScore(matchScore)
                .build();

        referralRequest = referralRequestRepository.save(referralRequest);

        // Send email notification to employee
        emailService.sendReferralRequestEmail(referralRequest);

        // Update job seeker reputation
        updateJobSeekerReputation(jobSeeker, null);

        log.info("Referral request sent from {} to {} for role {} at {}",
                jobSeeker.getEmail(), employee.getEmail(), request.getTargetRole(), request.getTargetCompany());

        return ReferralRequestResponse.from(referralRequest);
    }

    @Transactional
    public ReferralRequestResponse respondToReferralRequest(Long requestId, RespondToReferralRequest request, User employee) {
        ReferralRequest referralRequest = referralRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Referral request not found"));

        if (!referralRequest.getEmployee().getId().equals(employee.getId())) {
            throw new UnauthorizedException("This referral request is not for you");
        }

        if (referralRequest.getStatus() != ReferralRequest.Status.PENDING) {
            throw new BadRequestException("This request has already been responded to");
        }

        String action = request.getAction().toUpperCase();

        if ("ACCEPTED".equals(action)) {
            referralRequest.setStatus(ReferralRequest.Status.ACCEPTED);
            emailService.sendReferralAcceptedEmail(referralRequest);

            // Increment slot usage
            EmployeeProfile profile = employeeProfileRepository.findByUser(employee)
                    .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found"));
            profile.setReferralsUsedThisMonth(profile.getReferralsUsedThisMonth() + 1);
            employeeProfileRepository.save(profile);

        } else if ("REJECTED".equals(action)) {
            referralRequest.setStatus(ReferralRequest.Status.REJECTED);
            emailService.sendReferralRejectedEmail(referralRequest);
        } else {
            throw new BadRequestException("Invalid action. Use ACCEPTED or REJECTED");
        }

        referralRequest.setEmployeeNote(request.getNote());
        referralRequest.setRespondedAt(LocalDateTime.now());
        referralRequest = referralRequestRepository.save(referralRequest);

        // Update employee reputation
        updateEmployeeReputation(employee);

        return ReferralRequestResponse.from(referralRequest);
    }

    @Transactional
    public ReferralRequestResponse markAsReferred(Long requestId, User employee) {
        ReferralRequest referralRequest = referralRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Referral request not found"));

        if (!referralRequest.getEmployee().getId().equals(employee.getId())) {
            throw new UnauthorizedException("This referral request is not yours");
        }

        if (referralRequest.getStatus() != ReferralRequest.Status.ACCEPTED) {
            throw new BadRequestException("Request must be in ACCEPTED state to mark as referred");
        }

        referralRequest.setStatus(ReferralRequest.Status.REFERRED);
        referralRequest.setReferredAt(LocalDateTime.now());
        referralRequest = referralRequestRepository.save(referralRequest);

        emailService.sendReferralSubmittedEmail(referralRequest);
        updateEmployeeReputation(employee);

        return ReferralRequestResponse.from(referralRequest);
    }

    @Transactional
    public ReferralRequestResponse markAsHired(Long requestId, User currentUser) {
        ReferralRequest referralRequest = referralRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Referral request not found"));

        boolean isJobSeeker = referralRequest.getJobSeeker().getId().equals(currentUser.getId());
        boolean isEmployee = referralRequest.getEmployee().getId().equals(currentUser.getId());

        if (!isJobSeeker && !isEmployee) {
            throw new UnauthorizedException("You are not part of this referral request");
        }

        if (referralRequest.getStatus() != ReferralRequest.Status.REFERRED) {
            throw new BadRequestException("Request must be in REFERRED state to mark as hired");
        }

        referralRequest.setStatus(ReferralRequest.Status.HIRED);
        referralRequest.setClosedAt(LocalDateTime.now());
        referralRequest = referralRequestRepository.save(referralRequest);

        // Major reputation boost for both parties
        updateHiredReputation(referralRequest.getEmployee(), referralRequest.getJobSeeker());

        log.info("🎉 Hired! {} got a job at {} via referral from {}",
                referralRequest.getJobSeeker().getFullName(),
                referralRequest.getTargetCompany(),
                referralRequest.getEmployee().getFullName());

        return ReferralRequestResponse.from(referralRequest);
    }

    @Transactional
    public ReferralRequestResponse withdrawRequest(Long requestId, User jobSeeker) {
        ReferralRequest referralRequest = referralRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Referral request not found"));

        if (!referralRequest.getJobSeeker().getId().equals(jobSeeker.getId())) {
            throw new UnauthorizedException("This is not your request");
        }

        if (!List.of(ReferralRequest.Status.PENDING).contains(referralRequest.getStatus())) {
            throw new BadRequestException("Only pending requests can be withdrawn");
        }

        referralRequest.setStatus(ReferralRequest.Status.WITHDRAWN);
        referralRequest.setClosedAt(LocalDateTime.now());
        referralRequest = referralRequestRepository.save(referralRequest);

        return ReferralRequestResponse.from(referralRequest);
    }

    public PageResponse<ReferralRequestResponse> getMyRequestsAsJobSeeker(User jobSeeker, int page, int size, String status) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ReferralRequest> requests;

        if (status != null && !status.isBlank()) {
            ReferralRequest.Status statusEnum = ReferralRequest.Status.valueOf(status.toUpperCase());
            requests = referralRequestRepository.findByJobSeekerAndStatusOrderByCreatedAtDesc(jobSeeker, statusEnum, pageable);
        } else {
            requests = referralRequestRepository.findByJobSeekerOrderByCreatedAtDesc(jobSeeker, pageable);
        }

        return buildPageResponse(requests);
    }

    public PageResponse<ReferralRequestResponse> getMyRequestsAsEmployee(User employee, int page, int size, String status) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ReferralRequest> requests;

        if (status != null && !status.isBlank()) {
            ReferralRequest.Status statusEnum = ReferralRequest.Status.valueOf(status.toUpperCase());
            requests = referralRequestRepository.findByEmployeeAndStatusOrderByCreatedAtDesc(employee, statusEnum, pageable);
        } else {
            requests = referralRequestRepository.findByEmployeeOrderByCreatedAtDesc(employee, pageable);
        }

        return buildPageResponse(requests);
    }

    public DashboardResponse getDashboard(User user) {
        long pending, accepted, referred, hired;

        if (user.getRole() == User.Role.EMPLOYEE) {
            pending = referralRequestRepository.countByEmployeeIdAndStatus(user.getId(), ReferralRequest.Status.PENDING);
            accepted = referralRequestRepository.countByEmployeeIdAndStatus(user.getId(), ReferralRequest.Status.ACCEPTED);
            referred = referralRequestRepository.countByEmployeeIdAndStatus(user.getId(), ReferralRequest.Status.REFERRED);
            hired = referralRequestRepository.countByEmployeeIdAndStatus(user.getId(), ReferralRequest.Status.HIRED);
        } else {
            pending = referralRequestRepository.countByJobSeekerIdAndStatus(user.getId(), ReferralRequest.Status.PENDING);
            accepted = referralRequestRepository.countByJobSeekerIdAndStatus(user.getId(), ReferralRequest.Status.ACCEPTED);
            referred = referralRequestRepository.countByJobSeekerIdAndStatus(user.getId(), ReferralRequest.Status.REFERRED);
            hired = referralRequestRepository.countByJobSeekerIdAndStatus(user.getId(), ReferralRequest.Status.HIRED);
        }

        ReputationScore rep = reputationScoreRepository.findByUser(user).orElse(null);
        ReputationResponse repResponse = rep != null ? ReputationResponse.from(rep) : null;

        Integer slotsRemaining = null;
        if (user.getRole() == User.Role.EMPLOYEE) {
            EmployeeProfile profile = employeeProfileRepository.findByUser(user).orElse(null);
            if (profile != null) {
                slotsRemaining = profile.getMaxReferralsPerMonth() - profile.getReferralsUsedThisMonth();
            }
        }

        return DashboardResponse.builder()
                .pendingRequests(pending)
                .acceptedRequests(accepted)
                .referredCount(referred)
                .hiredCount(hired)
                .reputation(repResponse)
                .slotsRemaining(slotsRemaining)
                .build();
    }

    // Scheduled job: expire old pending requests daily
    @Scheduled(cron = "0 0 2 * * *") // runs at 2 AM every day
    @Transactional
    public void expireOldRequests() {
        LocalDateTime expiryDate = LocalDateTime.now().minusDays(7);
        int expired = referralRequestRepository.expireOldRequests(expiryDate);
        log.info("Expired {} old referral requests", expired);
    }

    // Scheduled job: reset monthly referral counts on 1st of every month
    @Scheduled(cron = "0 0 0 1 * *")
    @Transactional
    public void resetMonthlyReferralCounts() {
        List<EmployeeProfile> profiles = employeeProfileRepository.findAll();
        profiles.forEach(p -> {
            p.setReferralsUsedThisMonth(0);
            p.setReferralCountResetDate(LocalDateTime.now());
        });
        employeeProfileRepository.saveAll(profiles);
        log.info("Reset monthly referral counts for {} employees", profiles.size());
    }

    private double computeQuickMatchScore(JobSeekerProfile jobSeeker, EmployeeProfile employee, String targetRole) {
        if (jobSeeker == null) return 50.0;

        double score = 50.0;
        List<String> referrerRoles = employee.getRolesWillingToReferFor();
        if (referrerRoles != null && !referrerRoles.isEmpty()) {
            boolean roleMatch = referrerRoles.stream()
                    .anyMatch(r -> r.toLowerCase().contains(targetRole.toLowerCase()) ||
                                  targetRole.toLowerCase().contains(r.toLowerCase()));
            if (roleMatch) score += 25.0;
        }
        if (jobSeeker.getResumeUrl() != null) score += 10.0;
        if (jobSeeker.getLinkedinUrl() != null) score += 10.0;
        if (jobSeeker.getSkills() != null && !jobSeeker.getSkills().isEmpty()) score += 5.0;
        return Math.min(100.0, score);
    }

    private void updateEmployeeReputation(User employee) {
        ReputationScore rep = reputationScoreRepository.findByUser(employee)
                .orElse(ReputationScore.builder().user(employee).build());

        long accepted = referralRequestRepository.countByEmployeeIdAndStatus(employee.getId(), ReferralRequest.Status.ACCEPTED);
        long rejected = referralRequestRepository.countByEmployeeIdAndStatus(employee.getId(), ReferralRequest.Status.REJECTED);
        long referred = referralRequestRepository.countByEmployeeIdAndStatus(employee.getId(), ReferralRequest.Status.REFERRED);
        long hired = referralRequestRepository.countByEmployeeIdAndStatus(employee.getId(), ReferralRequest.Status.HIRED);

        long total = accepted + rejected;
        rep.setRequestsAccepted((int) accepted);
        rep.setRequestsRejected((int) rejected);
        rep.setTotalReferralsSent((int) referred);
        rep.setSuccessfulHires((int) hired);
        rep.setTotalInteractions((int) (total));
        rep.setResponseRate(total > 0 ? (double) (accepted + rejected) / total : 0.0);
        rep.recalculateScore();
        reputationScoreRepository.save(rep);
    }

    private void updateJobSeekerReputation(User jobSeeker, ReputationScore existing) {
        ReputationScore rep = reputationScoreRepository.findByUser(jobSeeker)
                .orElse(ReputationScore.builder().user(jobSeeker).build());
        long total = referralRequestRepository.countByJobSeekerIdAndStatus(jobSeeker.getId(), ReferralRequest.Status.PENDING)
                + referralRequestRepository.countByJobSeekerIdAndStatus(jobSeeker.getId(), ReferralRequest.Status.ACCEPTED);
        rep.setTotalRequestsSent((int) total);
        rep.setTotalInteractions((int) total);
        rep.recalculateScore();
        reputationScoreRepository.save(rep);
    }

    private void updateHiredReputation(User employee, User jobSeeker) {
        updateEmployeeReputation(employee);
        updateJobSeekerReputation(jobSeeker, null);
    }

    private PageResponse<ReferralRequestResponse> buildPageResponse(Page<ReferralRequest> page) {
        return PageResponse.<ReferralRequestResponse>builder()
                .content(page.getContent().stream().map(ReferralRequestResponse::from).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
