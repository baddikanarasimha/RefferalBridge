package com.referralbridge.service.impl;

import com.referralbridge.dto.request.ProfileRequests.*;
import com.referralbridge.dto.response.ApiResponses.*;
import com.referralbridge.entity.EmployeeProfile;
import com.referralbridge.entity.JobSeekerProfile;
import com.referralbridge.entity.ReputationScore;
import com.referralbridge.entity.User;
import com.referralbridge.exception.BadRequestException;
import com.referralbridge.exception.ResourceNotFoundException;
import com.referralbridge.repository.EmployeeProfileRepository;
import com.referralbridge.repository.JobSeekerProfileRepository;
import com.referralbridge.repository.ReputationScoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProfileService {

    private final EmployeeProfileRepository employeeProfileRepository;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;
    private final ReputationScoreRepository reputationScoreRepository;

    @Transactional
    public EmployeeProfileResponse createOrUpdateEmployeeProfile(EmployeeProfileRequest request, User user) {
        if (user.getRole() != User.Role.EMPLOYEE) {
            throw new BadRequestException("Only employees can create an employee profile");
        }

        EmployeeProfile profile = employeeProfileRepository.findByUser(user)
                .orElse(EmployeeProfile.builder().user(user).build());

        profile.setCompany(request.getCompany());
        profile.setDesignation(request.getDesignation());
        profile.setDepartment(request.getDepartment());
        profile.setYearsOfExperience(request.getYearsOfExperience());
        profile.setLinkedinUrl(request.getLinkedinUrl());
        profile.setWorkEmail(request.getWorkEmail());
        profile.setWillingToRefer(request.isWillingToRefer());
        profile.setMaxReferralsPerMonth(request.getMaxReferralsPerMonth() != null ? request.getMaxReferralsPerMonth() : 3);
        profile.setRolesWillingToReferFor(request.getRolesWillingToReferFor());
        profile.setBio(request.getBio());

        profile = employeeProfileRepository.save(profile);
        updateProfileCompleteness(user);

        return getEmployeeProfileResponse(profile);
    }

    @Transactional
    public JobSeekerProfileResponse createOrUpdateJobSeekerProfile(JobSeekerProfileRequest request, User user) {
        if (user.getRole() != User.Role.JOB_SEEKER) {
            throw new BadRequestException("Only job seekers can create a job seeker profile");
        }

        JobSeekerProfile profile = jobSeekerProfileRepository.findByUser(user)
                .orElse(JobSeekerProfile.builder().user(user).build());

        profile.setExperienceLevel(request.getExperienceLevel());
        profile.setYearsOfExperience(request.getYearsOfExperience());
        profile.setCurrentLocation(request.getCurrentLocation());
        profile.setLinkedinUrl(request.getLinkedinUrl());
        profile.setPortfolioUrl(request.getPortfolioUrl());
        profile.setSummary(request.getSummary());
        profile.setSkills(request.getSkills());
        profile.setTargetRoles(request.getTargetRoles());
        profile.setTargetCompanies(request.getTargetCompanies());
        profile.setCurrentCompany(request.getCurrentCompany());
        profile.setCurrentRole(request.getCurrentRole());

        profile = jobSeekerProfileRepository.save(profile);
        updateProfileCompleteness(user);

        return getJobSeekerProfileResponse(profile);
    }

    public EmployeeProfileResponse getEmployeeProfile(Long userId) {
        EmployeeProfile profile = employeeProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found"));
        return getEmployeeProfileResponse(profile);
    }

    public JobSeekerProfileResponse getJobSeekerProfile(Long userId) {
        JobSeekerProfile profile = jobSeekerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Job seeker profile not found"));
        return getJobSeekerProfileResponse(profile);
    }

    public PageResponse<EmployeeProfileResponse> searchEmployees(String company, int page, int size) {
        Page<EmployeeProfile> profiles = employeeProfileRepository
                .searchByCompany(company, PageRequest.of(page, size));

        List<EmployeeProfileResponse> responses = profiles.getContent()
                .stream()
                .map(this::getEmployeeProfileResponse)
                .toList();

        return PageResponse.<EmployeeProfileResponse>builder()
                .content(responses)
                .pageNumber(page)
                .pageSize(size)
                .totalElements(profiles.getTotalElements())
                .totalPages(profiles.getTotalPages())
                .last(profiles.isLast())
                .build();
    }

    public List<String> getCompaniesWithReferrers() {
        return employeeProfileRepository.findAllCompaniesWithWillingReferrers();
    }

    @Transactional
    public EmployeeProfileResponse updateWillingness(UpdateWillingnessRequest request, User user) {
        EmployeeProfile profile = employeeProfileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Please create your profile first"));

        profile.setWillingToRefer(request.isWillingToRefer());
        if (request.getMaxReferralsPerMonth() != null) {
            profile.setMaxReferralsPerMonth(request.getMaxReferralsPerMonth());
        }
        if (request.getRolesWillingToReferFor() != null) {
            profile.setRolesWillingToReferFor(request.getRolesWillingToReferFor());
        }

        profile = employeeProfileRepository.save(profile);
        return getEmployeeProfileResponse(profile);
    }

    @Transactional
    public void updateResumeUrl(String resumeUrl, User user) {
        JobSeekerProfile profile = jobSeekerProfileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Please create your profile first"));
        profile.setResumeUrl(resumeUrl);
        jobSeekerProfileRepository.save(profile);
        updateProfileCompleteness(user);
    }

    private void updateProfileCompleteness(User user) {
        ReputationScore rep = reputationScoreRepository.findByUser(user)
                .orElse(ReputationScore.builder().user(user).build());

        int completeness = 0;
        if (user.getRole() == User.Role.EMPLOYEE) {
            Optional<EmployeeProfile> profileOpt = employeeProfileRepository.findByUser(user);
            if (profileOpt.isPresent()) {
                EmployeeProfile p = profileOpt.get();
                if (p.getCompany() != null) completeness += 20;
                if (p.getDesignation() != null) completeness += 20;
                if (p.getLinkedinUrl() != null) completeness += 20;
                if (p.getBio() != null) completeness += 20;
                if (p.getRolesWillingToReferFor() != null && !p.getRolesWillingToReferFor().isEmpty()) completeness += 20;
            }
        } else if (user.getRole() == User.Role.JOB_SEEKER) {
            Optional<JobSeekerProfile> profileOpt = jobSeekerProfileRepository.findByUser(user);
            if (profileOpt.isPresent()) {
                JobSeekerProfile p = profileOpt.get();
                if (p.getSkills() != null && !p.getSkills().isEmpty()) completeness += 20;
                if (p.getResumeUrl() != null) completeness += 25;
                if (p.getLinkedinUrl() != null) completeness += 20;
                if (p.getSummary() != null) completeness += 15;
                if (p.getTargetCompanies() != null && !p.getTargetCompanies().isEmpty()) completeness += 10;
                if (p.getTargetRoles() != null && !p.getTargetRoles().isEmpty()) completeness += 10;
            }
        }

        rep.setProfileCompleteness(completeness);
        rep.recalculateScore();
        reputationScoreRepository.save(rep);
    }

    private EmployeeProfileResponse getEmployeeProfileResponse(EmployeeProfile profile) {
        ReputationScore rep = reputationScoreRepository.findByUser(profile.getUser()).orElse(null);
        return EmployeeProfileResponse.from(profile, rep);
    }

    private JobSeekerProfileResponse getJobSeekerProfileResponse(JobSeekerProfile profile) {
        ReputationScore rep = reputationScoreRepository.findByUser(profile.getUser()).orElse(null);
        return JobSeekerProfileResponse.from(profile, rep);
    }
}
