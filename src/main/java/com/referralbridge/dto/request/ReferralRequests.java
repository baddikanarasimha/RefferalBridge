package com.referralbridge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class ReferralRequests {

    @Data
    public static class SendReferralRequest {
        @NotNull(message = "Employee ID is required")
        private Long employeeId;

        @NotBlank(message = "Target role is required")
        private String targetRole;

        @NotBlank(message = "Target company is required")
        private String targetCompany;

        private String jobPostingUrl;

        @NotBlank(message = "Message is required")
        @Size(min = 50, max = 1000, message = "Message must be between 50 and 1000 characters")
        private String message;
    }

    @Data
    public static class RespondToReferralRequest {
        @NotNull(message = "Action is required — ACCEPTED or REJECTED")
        private String action; // ACCEPTED or REJECTED

        @Size(max = 500)
        private String note; // optional note for acceptance or reason for rejection
    }

    @Data
    public static class MarkAsReferredRequest {
        private String note;
    }

    @Data
    public static class MarkAsHiredRequest {
        private String note;
    }
}
