package com.referralbridge.dto.response;

import com.referralbridge.entity.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

public class ApiResponses {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private String tokenType = "Bearer";
        private UserResponse user;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserResponse {
        private Long id;
        private String email;
        private String fullName;
        private String role;
        private boolean verified;
        private LocalDateTime createdAt;

        public static UserResponse from(User user) {
            return UserResponse.builder()
                    .id(user.getId())
                    .email(user.getEmail())
                    .fullName(user.getFullName())
                    .role(user.getRole().name())
                    .verified(user.isVerified())
                    .createdAt(user.getCreatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeProfileResponse {
        private Long id;
        private Long userId;
        private String fullName;
        private String email;
        private String company;
        private String designation;
        private String department;
        private Integer yearsOfExperience;
        private String linkedinUrl;
        private boolean verified;
        private boolean willingToRefer;
        private Integer maxReferralsPerMonth;
        private Integer referralsUsedThisMonth;
        private List<String> rolesWillingToReferFor;
        private String bio;
        private ReputationResponse reputation;

        public static EmployeeProfileResponse from(EmployeeProfile profile, ReputationScore reputation) {
            return EmployeeProfileResponse.builder()
                    .id(profile.getId())
                    .userId(profile.getUser().getId())
                    .fullName(profile.getUser().getFullName())
                    .email(profile.getUser().getEmail())
                    .company(profile.getCompany())
                    .designation(profile.getDesignation())
                    .department(profile.getDepartment())
                    .yearsOfExperience(profile.getYearsOfExperience())
                    .linkedinUrl(profile.getLinkedinUrl())
                    .verified(profile.isVerified())
                    .willingToRefer(profile.isWillingToRefer())
                    .maxReferralsPerMonth(profile.getMaxReferralsPerMonth())
                    .referralsUsedThisMonth(profile.getReferralsUsedThisMonth())
                    .rolesWillingToReferFor(profile.getRolesWillingToReferFor())
                    .bio(profile.getBio())
                    .reputation(reputation != null ? ReputationResponse.from(reputation) : null)
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JobSeekerProfileResponse {
        private Long id;
        private Long userId;
        private String fullName;
        private String email;
        private String experienceLevel;
        private Integer yearsOfExperience;
        private String currentLocation;
        private String resumeUrl;
        private String linkedinUrl;
        private String portfolioUrl;
        private String summary;
        private List<String> skills;
        private List<String> targetRoles;
        private List<String> targetCompanies;
        private String currentCompany;
        private String currentRole;
        private ReputationResponse reputation;

        public static JobSeekerProfileResponse from(JobSeekerProfile profile, ReputationScore reputation) {
            return JobSeekerProfileResponse.builder()
                    .id(profile.getId())
                    .userId(profile.getUser().getId())
                    .fullName(profile.getUser().getFullName())
                    .email(profile.getUser().getEmail())
                    .experienceLevel(profile.getExperienceLevel() != null ? profile.getExperienceLevel().name() : null)
                    .yearsOfExperience(profile.getYearsOfExperience())
                    .currentLocation(profile.getCurrentLocation())
                    .resumeUrl(profile.getResumeUrl())
                    .linkedinUrl(profile.getLinkedinUrl())
                    .portfolioUrl(profile.getPortfolioUrl())
                    .summary(profile.getSummary())
                    .skills(profile.getSkills())
                    .targetRoles(profile.getTargetRoles())
                    .targetCompanies(profile.getTargetCompanies())
                    .currentCompany(profile.getCurrentCompany())
                    .currentRole(profile.getCurrentRole())
                    .reputation(reputation != null ? ReputationResponse.from(reputation) : null)
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReferralRequestResponse {
        private Long id;
        private Long jobSeekerId;
        private String jobSeekerName;
        private String jobSeekerEmail;
        private Long employeeId;
        private String employeeName;
        private String employeeCompany;
        private String targetRole;
        private String targetCompany;
        private String jobPostingUrl;
        private String message;
        private String status;
        private String employeeNote;
        private Double matchScore;
        private LocalDateTime createdAt;
        private LocalDateTime respondedAt;
        private LocalDateTime referredAt;

        public static ReferralRequestResponse from(ReferralRequest r) {
            return ReferralRequestResponse.builder()
                    .id(r.getId())
                    .jobSeekerId(r.getJobSeeker().getId())
                    .jobSeekerName(r.getJobSeeker().getFullName())
                    .jobSeekerEmail(r.getJobSeeker().getEmail())
                    .employeeId(r.getEmployee().getId())
                    .employeeName(r.getEmployee().getFullName())
                    .targetRole(r.getTargetRole())
                    .targetCompany(r.getTargetCompany())
                    .jobPostingUrl(r.getJobPostingUrl())
                    .message(r.getMessage())
                    .status(r.getStatus().name())
                    .employeeNote(r.getEmployeeNote())
                    .matchScore(r.getMatchScore())
                    .createdAt(r.getCreatedAt())
                    .respondedAt(r.getRespondedAt())
                    .referredAt(r.getReferredAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReputationResponse {
        private Double overallScore;
        private String badge;
        private Integer totalInteractions;
        private Double responseRate;
        private Integer successfulHires;
        private Integer totalReferralsSent;

        public static ReputationResponse from(ReputationScore score) {
            return ReputationResponse.builder()
                    .overallScore(score.getOverallScore())
                    .badge(score.getBadge().name())
                    .totalInteractions(score.getTotalInteractions())
                    .responseRate(score.getResponseRate())
                    .successfulHires(score.getSuccessfulHires())
                    .totalReferralsSent(score.getTotalReferralsSent())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DashboardResponse {
        private Long pendingRequests;
        private Long acceptedRequests;
        private Long referredCount;
        private Long hiredCount;
        private ReputationResponse reputation;
        private List<String> topCompanies; // for job seekers
        private Integer slotsRemaining;    // for employees
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MatchedEmployeeResponse {
        private Long employeeId;
        private String fullName;
        private String company;
        private String designation;
        private String linkedinUrl;
        private Double matchScore;
        private String badge;
        private boolean willingToRefer;
        private Integer slotsAvailable;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MessageResponse {
        private String message;
        private boolean success;

        public static MessageResponse success(String message) {
            return new MessageResponse(message, true);
        }

        public static MessageResponse error(String message) {
            return new MessageResponse(message, false);
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageResponse<T> {
        private List<T> content;
        private int pageNumber;
        private int pageSize;
        private long totalElements;
        private int totalPages;
        private boolean last;
    }
}
