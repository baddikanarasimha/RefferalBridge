package com.referralbridge.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reputation_scores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReputationScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // Common fields
    @Builder.Default
    private Double overallScore = 50.0; // starts at 50, range 0-100

    @Builder.Default
    private Integer totalInteractions = 0;

    // Employee-specific
    @Builder.Default
    private Integer totalReferralsSent = 0;

    @Builder.Default
    private Integer successfulHires = 0;

    @Builder.Default
    private Integer requestsAccepted = 0;

    @Builder.Default
    private Integer requestsRejected = 0;

    @Builder.Default
    private Double responseRate = 0.0; // % of requests responded to

    @Builder.Default
    private Double avgResponseTimeHours = 0.0;

    // Job seeker specific
    @Builder.Default
    private Integer totalRequestsSent = 0;

    @Builder.Default
    private Integer requestsWithdrawn = 0;

    @Builder.Default
    private Integer profileCompleteness = 0; // 0-100%

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Badge badge = Badge.NEWCOMER;

    @Builder.Default
    private LocalDateTime lastUpdated = LocalDateTime.now();

    public void recalculateScore() {
        // Score calculation logic
        double score = 50.0;

        if (totalInteractions > 0) {
            // Response rate factor (0-30 points for employees)
            score += (responseRate * 30);

            // Success rate factor
            if (totalReferralsSent > 0) {
                double successRate = (double) successfulHires / totalReferralsSent;
                score += (successRate * 20);
            }
        }

        // Profile completeness (0-20 points)
        score += (profileCompleteness * 0.20);

        this.overallScore = Math.min(100.0, Math.max(0.0, score));
        this.badge = calculateBadge();
        this.lastUpdated = LocalDateTime.now();
    }

    private Badge calculateBadge() {
        if (overallScore >= 90 && totalInteractions >= 20) return Badge.LEGEND;
        if (overallScore >= 75 && totalInteractions >= 10) return Badge.CHAMPION;
        if (overallScore >= 60 && totalInteractions >= 5) return Badge.TRUSTED;
        if (overallScore >= 40) return Badge.ACTIVE;
        return Badge.NEWCOMER;
    }

    public enum Badge {
        NEWCOMER, ACTIVE, TRUSTED, CHAMPION, LEGEND
    }
}
