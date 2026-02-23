package com.referralbridge.controller;

import com.referralbridge.dto.request.ProfileRequests.*;
import com.referralbridge.dto.response.ApiResponses.*;
import com.referralbridge.entity.User;
import com.referralbridge.service.impl.MatchingEngineService;
import com.referralbridge.service.impl.ProfileService;
import com.referralbridge.repository.JobSeekerProfileRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Profiles", description = "Employee and Job Seeker profile management")
public class ProfileController {

    private final ProfileService profileService;
    private final MatchingEngineService matchingEngineService;
    private final JobSeekerProfileRepository jobSeekerProfileRepository;

    // ===== EMPLOYEE PROFILE =====

    @PostMapping("/employee/profile")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Create or update employee profile")
    public ResponseEntity<EmployeeProfileResponse> saveEmployeeProfile(
            @Valid @RequestBody EmployeeProfileRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(profileService.createOrUpdateEmployeeProfile(request, user));
    }

    @GetMapping("/employee/profile/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Get my employee profile")
    public ResponseEntity<EmployeeProfileResponse> getMyEmployeeProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(profileService.getEmployeeProfile(user.getId()));
    }

    @GetMapping("/employee/profile/{userId}")
    @Operation(summary = "Get employee profile by user ID")
    public ResponseEntity<EmployeeProfileResponse> getEmployeeProfile(@PathVariable Long userId) {
        return ResponseEntity.ok(profileService.getEmployeeProfile(userId));
    }

    @PatchMapping("/employee/profile/willingness")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Update referral willingness and limits")
    public ResponseEntity<EmployeeProfileResponse> updateWillingness(
            @RequestBody UpdateWillingnessRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(profileService.updateWillingness(request, user));
    }

    // ===== JOB SEEKER PROFILE =====

    @PostMapping("/jobseeker/profile")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Create or update job seeker profile")
    public ResponseEntity<JobSeekerProfileResponse> saveJobSeekerProfile(
            @Valid @RequestBody JobSeekerProfileRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(profileService.createOrUpdateJobSeekerProfile(request, user));
    }

    @GetMapping("/jobseeker/profile/me")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Get my job seeker profile")
    public ResponseEntity<JobSeekerProfileResponse> getMyJobSeekerProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(profileService.getJobSeekerProfile(user.getId()));
    }

    @GetMapping("/jobseeker/profile/{userId}")
    @Operation(summary = "Get job seeker profile by user ID")
    public ResponseEntity<JobSeekerProfileResponse> getJobSeekerProfile(@PathVariable Long userId) {
        return ResponseEntity.ok(profileService.getJobSeekerProfile(userId));
    }

    // ===== MATCHING ENGINE =====

    @GetMapping("/jobseeker/matches")
    @PreAuthorize("hasRole('JOB_SEEKER')")
    @Operation(summary = "Get smart-matched employees for referral",
            description = "Returns a ranked list of employees sorted by match score based on your target companies and roles")
    public ResponseEntity<List<MatchedEmployeeResponse>> getMatches(@AuthenticationPrincipal User user) {
        var profile = jobSeekerProfileRepository.findByUser(user)
                .orElseThrow(() -> new com.referralbridge.exception.ResourceNotFoundException(
                        "Please create your job seeker profile first to get matches"));
        return ResponseEntity.ok(matchingEngineService.findMatchesForJobSeeker(profile));
    }

    // ===== PUBLIC / DISCOVERY =====

    @GetMapping("/public/companies")
    @Operation(summary = "Get all companies that have willing referrers")
    public ResponseEntity<List<String>> getCompanies() {
        return ResponseEntity.ok(profileService.getCompaniesWithReferrers());
    }

    @GetMapping("/public/employees/search")
    @Operation(summary = "Search employees by company name")
    public ResponseEntity<PageResponse<EmployeeProfileResponse>> searchEmployees(
            @RequestParam String company,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(profileService.searchEmployees(company, page, size));
    }
}
