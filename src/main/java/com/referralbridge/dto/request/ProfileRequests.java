package com.referralbridge.dto.request;

import com.referralbridge.entity.JobSeekerProfile;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

public class ProfileRequests {

    @Data
    public static class EmployeeProfileRequest {
        @NotBlank(message = "Company name is required")
        private String company;

        @NotBlank(message = "Designation is required")
        private String designation;

        private String department;

        @Min(0)
        private Integer yearsOfExperience;

        private String linkedinUrl;

        private String workEmail;

        private boolean willingToRefer = true;

        private Integer maxReferralsPerMonth = 3;

        private List<String> rolesWillingToReferFor;

        private String bio;
    }

    @Data
    public static class JobSeekerProfileRequest {
        private JobSeekerProfile.ExperienceLevel experienceLevel;

        private Integer yearsOfExperience;

        private String currentLocation;

        private String linkedinUrl;

        private String portfolioUrl;

        private String summary;

        @NotNull(message = "Skills are required")
        private List<String> skills;

        private List<String> targetRoles;

        private List<String> targetCompanies;

        private String currentCompany;

        private String currentRole;
    }

    @Data
    public static class UpdateWillingnessRequest {
        private boolean willingToRefer;
        private Integer maxReferralsPerMonth;
        private List<String> rolesWillingToReferFor;
    }
}
