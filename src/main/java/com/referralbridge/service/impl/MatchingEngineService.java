package com.referralbridge.service.impl;

import com.referralbridge.dto.response.ApiResponses.MatchedEmployeeResponse;
import com.referralbridge.entity.EmployeeProfile;
import com.referralbridge.entity.JobSeekerProfile;
import com.referralbridge.entity.ReputationScore;
import com.referralbridge.repository.EmployeeProfileRepository;
import com.referralbridge.repository.ReputationScoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Smart Matching Engine
 *
 * Scores compatibility between a job seeker and employees at their target companies.
 * Score is weighted across multiple factors to surface the best referral candidates.
 *
 * Scoring breakdown (total 100 points):
 * - Company match:          30 pts  (exact match = 30, partial = 15)
 * - Role alignment:         25 pts  (employee refers for matching roles)
 * - Reputation/Trust:       20 pts  (employee's response rate and success history)
 * - Slot availability:      15 pts  (penalizes if almost at monthly limit)
 * - Profile completeness:   10 pts  (both profiles filled = better communication)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchingEngineService {

    private final EmployeeProfileRepository employeeProfileRepository;
    private final ReputationScoreRepository reputationScoreRepository;

    public List<MatchedEmployeeResponse> findMatchesForJobSeeker(JobSeekerProfile jobSeeker) {
        List<String> targetCompanies = jobSeeker.getTargetCompanies();
        List<String> targetRoles = jobSeeker.getTargetRoles();

        if (targetCompanies == null || targetCompanies.isEmpty()) {
            // If no target companies, return top-rated willing referrers
            return employeeProfileRepository.findAll().stream()
                    .filter(e -> e.isWillingToRefer() && e.hasReferralSlotAvailable())
                    .map(e -> buildMatchResponse(e, calculateGeneralScore(e), jobSeeker))
                    .sorted(Comparator.comparingDouble(MatchedEmployeeResponse::getMatchScore).reversed())
                    .limit(20)
                    .collect(Collectors.toList());
        }

        List<MatchedEmployeeResponse> results = new ArrayList<>();

        for (String company : targetCompanies) {
            List<EmployeeProfile> candidates = employeeProfileRepository
                    .findWillingReferrersAtCompany(company);

            for (EmployeeProfile employee : candidates) {
                double score = computeMatchScore(employee, jobSeeker, company, targetRoles);
                results.add(buildMatchResponse(employee, score, jobSeeker));
            }
        }

        // Sort by score descending, remove duplicates (same employee from multiple company searches)
        return results.stream()
                .collect(Collectors.toMap(
                        MatchedEmployeeResponse::getEmployeeId,
                        r -> r,
                        (r1, r2) -> r1.getMatchScore() >= r2.getMatchScore() ? r1 : r2
                ))
                .values()
                .stream()
                .sorted(Comparator.comparingDouble(MatchedEmployeeResponse::getMatchScore).reversed())
                .limit(30)
                .collect(Collectors.toList());
    }

    /**
     * Main scoring algorithm.
     */
    private double computeMatchScore(EmployeeProfile employee, JobSeekerProfile jobSeeker,
                                     String targetCompany, List<String> targetRoles) {
        double score = 0.0;

        // 1. Company Match (30 pts)
        score += scoreCompanyMatch(employee.getCompany(), targetCompany);

        // 2. Role Alignment (25 pts)
        score += scoreRoleAlignment(employee.getRolesWillingToReferFor(), targetRoles);

        // 3. Reputation Score (20 pts)
        score += scoreReputation(employee.getUser().getId());

        // 4. Slot Availability (15 pts)
        score += scoreSlotAvailability(employee);

        // 5. Profile Completeness (10 pts)
        score += scoreProfileCompleteness(employee, jobSeeker);

        return Math.min(100.0, Math.max(0.0, score));
    }

    private double scoreCompanyMatch(String employeeCompany, String targetCompany) {
        if (employeeCompany == null || targetCompany == null) return 0;
        if (employeeCompany.equalsIgnoreCase(targetCompany)) return 30.0;
        if (employeeCompany.toLowerCase().contains(targetCompany.toLowerCase()) ||
            targetCompany.toLowerCase().contains(employeeCompany.toLowerCase())) return 15.0;
        return 0;
    }

    private double scoreRoleAlignment(List<String> referrerRoles, List<String> seekerTargetRoles) {
        if (referrerRoles == null || referrerRoles.isEmpty()) return 12.5; // neutral
        if (seekerTargetRoles == null || seekerTargetRoles.isEmpty()) return 12.5;

        long matchCount = seekerTargetRoles.stream()
                .filter(targetRole -> referrerRoles.stream()
                        .anyMatch(referrerRole ->
                                referrerRole.toLowerCase().contains(targetRole.toLowerCase()) ||
                                targetRole.toLowerCase().contains(referrerRole.toLowerCase())))
                .count();

        if (matchCount == 0) return 5.0;
        double matchRatio = (double) matchCount / seekerTargetRoles.size();
        return 5.0 + (matchRatio * 20.0);
    }

    private double scoreReputation(Long employeeUserId) {
        Optional<ReputationScore> reputationOpt = reputationScoreRepository.findByUserId(employeeUserId);
        if (reputationOpt.isEmpty()) return 10.0; // neutral for newcomers

        ReputationScore reputation = reputationOpt.get();
        double responseRateScore = reputation.getResponseRate() * 10.0; // up to 10 pts
        double successScore = Math.min(10.0, reputation.getSuccessfulHires() * 2.0); // up to 10 pts
        return responseRateScore + successScore;
    }

    private double scoreSlotAvailability(EmployeeProfile employee) {
        if (!employee.hasReferralSlotAvailable()) return 0;

        int max = employee.getMaxReferralsPerMonth();
        int used = employee.getReferralsUsedThisMonth();
        int remaining = max - used;

        if (remaining >= max) return 15.0; // full availability
        if (remaining > 0) return 7.5 + ((double) remaining / max * 7.5);
        return 0;
    }

    private double scoreProfileCompleteness(EmployeeProfile employee, JobSeekerProfile jobSeeker) {
        int score = 0;
        if (employee.getLinkedinUrl() != null) score += 3;
        if (employee.getBio() != null) score += 2;
        if (jobSeeker.getResumeUrl() != null) score += 3;
        if (jobSeeker.getLinkedinUrl() != null) score += 2;
        return score;
    }

    private double calculateGeneralScore(EmployeeProfile employee) {
        return scoreReputation(employee.getUser().getId()) + scoreSlotAvailability(employee);
    }

    private MatchedEmployeeResponse buildMatchResponse(EmployeeProfile employee, double score,
                                                        JobSeekerProfile jobSeeker) {
        Optional<ReputationScore> reputation = reputationScoreRepository.findByUserId(employee.getUser().getId());

        return MatchedEmployeeResponse.builder()
                .employeeId(employee.getUser().getId())
                .fullName(employee.getUser().getFullName())
                .company(employee.getCompany())
                .designation(employee.getDesignation())
                .linkedinUrl(employee.getLinkedinUrl())
                .matchScore(Math.round(score * 10.0) / 10.0)
                .badge(reputation.map(r -> r.getBadge().name()).orElse("NEWCOMER"))
                .willingToRefer(employee.isWillingToRefer())
                .slotsAvailable(employee.getMaxReferralsPerMonth() - employee.getReferralsUsedThisMonth())
                .build();
    }
}
