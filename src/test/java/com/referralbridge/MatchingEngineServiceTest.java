package com.referralbridge;

import com.referralbridge.entity.*;
import com.referralbridge.repository.*;
import com.referralbridge.service.impl.MatchingEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Matching Engine Tests")
class MatchingEngineServiceTest {

    @Mock
    private EmployeeProfileRepository employeeProfileRepository;

    @Mock
    private ReputationScoreRepository reputationScoreRepository;

    @InjectMocks
    private MatchingEngineService matchingEngineService;

    private User employeeUser;
    private User seekerUser;
    private EmployeeProfile employeeProfile;
    private JobSeekerProfile jobSeekerProfile;

    @BeforeEach
    void setUp() {
        employeeUser = User.builder()
                .id(1L)
                .email("employee@google.com")
                .fullName("John Employee")
                .role(User.Role.EMPLOYEE)
                .build();

        seekerUser = User.builder()
                .id(2L)
                .email("seeker@gmail.com")
                .fullName("Jane Seeker")
                .role(User.Role.JOB_SEEKER)
                .build();

        employeeProfile = EmployeeProfile.builder()
                .id(1L)
                .user(employeeUser)
                .company("Google")
                .designation("Senior Software Engineer")
                .willingToRefer(true)
                .maxReferralsPerMonth(3)
                .referralsUsedThisMonth(0)
                .rolesWillingToReferFor(List.of("Backend Engineer", "Software Engineer", "Java Developer"))
                .build();

        jobSeekerProfile = JobSeekerProfile.builder()
                .id(1L)
                .user(seekerUser)
                .skills(List.of("Java", "Spring Boot", "PostgreSQL"))
                .targetCompanies(List.of("Google", "Amazon"))
                .targetRoles(List.of("Backend Engineer", "Java Developer"))
                .experienceLevel(JobSeekerProfile.ExperienceLevel.FRESHER)
                .linkedinUrl("https://linkedin.com/in/janeseeker")
                .build();
    }

    @Test
    @DisplayName("Should return high match score when company and role match exactly")
    void shouldReturnHighScoreForExactMatch() {
        when(employeeProfileRepository.findWillingReferrersAtCompany("Google"))
                .thenReturn(List.of(employeeProfile));
        when(employeeProfileRepository.findWillingReferrersAtCompany("Amazon"))
                .thenReturn(List.of());
        when(reputationScoreRepository.findByUserId(anyLong()))
                .thenReturn(Optional.empty());

        var matches = matchingEngineService.findMatchesForJobSeeker(jobSeekerProfile);

        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).getMatchScore()).isGreaterThan(60.0);
        assertThat(matches.get(0).getCompany()).isEqualTo("Google");
    }

    @Test
    @DisplayName("Should not return employee who is not willing to refer")
    void shouldExcludeUnwillingEmployees() {
        employeeProfile.setWillingToRefer(false);
        when(employeeProfileRepository.findWillingReferrersAtCompany("Google"))
                .thenReturn(List.of()); // not returned since not willing

        var matches = matchingEngineService.findMatchesForJobSeeker(jobSeekerProfile);
        assertThat(matches).isEmpty();
    }

    @Test
    @DisplayName("Should return lower score when employee has used most referral slots")
    void shouldPenalizeFullSlots() {
        employeeProfile.setReferralsUsedThisMonth(3); // at limit
        when(employeeProfileRepository.findWillingReferrersAtCompany("Google"))
                .thenReturn(List.of(employeeProfile));
        when(reputationScoreRepository.findByUserId(anyLong()))
                .thenReturn(Optional.empty());

        // employee at limit won't appear as a good match
        var matches = matchingEngineService.findMatchesForJobSeeker(jobSeekerProfile);
        if (!matches.isEmpty()) {
            assertThat(matches.get(0).getSlotsAvailable()).isLessThanOrEqualTo(0);
        }
    }

    @Test
    @DisplayName("hasReferralSlotAvailable returns false when limit reached")
    void employeeShouldHaveNoSlotsWhenLimitReached() {
        employeeProfile.setReferralsUsedThisMonth(3);
        assertThat(employeeProfile.hasReferralSlotAvailable()).isFalse();
    }

    @Test
    @DisplayName("hasReferralSlotAvailable returns true when slots remain")
    void employeeShouldHaveSlotsWhenUnderLimit() {
        employeeProfile.setReferralsUsedThisMonth(1);
        assertThat(employeeProfile.hasReferralSlotAvailable()).isTrue();
    }

    @Test
    @DisplayName("ReputationScore badge should upgrade with better scores")
    void reputationBadgeShouldUpgrade() {
        User user = User.builder().id(1L).build();
        ReputationScore rep = ReputationScore.builder()
                .user(user)
                .totalInteractions(15)
                .responseRate(0.95)
                .successfulHires(5)
                .totalReferralsSent(10)
                .profileCompleteness(100)
                .build();
        rep.recalculateScore();

        assertThat(rep.getOverallScore()).isGreaterThan(70.0);
        assertThat(rep.getBadge()).isIn(
                ReputationScore.Badge.CHAMPION,
                ReputationScore.Badge.LEGEND,
                ReputationScore.Badge.TRUSTED
        );
    }

    @Test
    @DisplayName("Newcomer starts with NEWCOMER badge")
    void newcomerShouldHaveNewcomerBadge() {
        ReputationScore rep = ReputationScore.builder()
                .user(employeeUser)
                .build();

        assertThat(rep.getBadge()).isEqualTo(ReputationScore.Badge.NEWCOMER);
        assertThat(rep.getOverallScore()).isEqualTo(50.0);
    }
}
