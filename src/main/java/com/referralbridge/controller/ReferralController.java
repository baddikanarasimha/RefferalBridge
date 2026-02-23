package com.referralbridge.controller;

import com.referralbridge.dto.request.ReferralRequests.*;
import com.referralbridge.dto.response.ApiResponses.*;
import com.referralbridge.entity.User;
import com.referralbridge.service.impl.ReferralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/referrals")
@RequiredArgsConstructor
@Tag(name = "Referrals", description = "Core referral request lifecycle management")
public class ReferralController {

    private final ReferralService referralService;

    @PostMapping("/send")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Send a referral request to an employee",
            description = "Job seekers send referral requests to specific employees. " +
                    "Include a compelling message (min 50 chars) explaining why you want to work there.")
    public ResponseEntity<ReferralRequestResponse> sendRequest(
            @Valid @RequestBody SendReferralRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(referralService.sendReferralRequest(request, user));
    }

    @PostMapping("/{requestId}/respond")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Accept or reject a referral request",
            description = "Employee responds to a pending referral request. Action must be ACCEPTED or REJECTED.")
    public ResponseEntity<ReferralRequestResponse> respond(
            @PathVariable Long requestId,
            @Valid @RequestBody RespondToReferralRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.respondToReferralRequest(requestId, request, user));
    }

    @PostMapping("/{requestId}/mark-referred")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Mark as referred",
            description = "Employee marks that they have submitted the referral in the company system")
    public ResponseEntity<ReferralRequestResponse> markReferred(
            @PathVariable Long requestId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.markAsReferred(requestId, user));
    }

    @PostMapping("/{requestId}/mark-hired")
    @Operation(summary = "Mark as hired",
            description = "Either party can report that the job seeker was hired. Triggers reputation boost!")
    public ResponseEntity<ReferralRequestResponse> markHired(
            @PathVariable Long requestId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.markAsHired(requestId, user));
    }

    @PostMapping("/{requestId}/withdraw")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Withdraw a pending referral request")
    public ResponseEntity<ReferralRequestResponse> withdraw(
            @PathVariable Long requestId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.withdrawRequest(requestId, user));
    }

    @GetMapping("/my-requests")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Get all my referral requests (as job seeker)",
            description = "Paginated list of referral requests sent by the current job seeker")
    public ResponseEntity<PageResponse<ReferralRequestResponse>> myRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.getMyRequestsAsJobSeeker(user, page, size, status));
    }

    @GetMapping("/incoming")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Get all incoming referral requests (as employee)",
            description = "Paginated list of referral requests received by the current employee")
    public ResponseEntity<PageResponse<ReferralRequestResponse>> incomingRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.getMyRequestsAsEmployee(user, page, size, status));
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard stats",
            description = "Returns counts of pending/accepted/referred/hired referrals and reputation score")
    public ResponseEntity<DashboardResponse> dashboard(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(referralService.getDashboard(user));
    }
}
