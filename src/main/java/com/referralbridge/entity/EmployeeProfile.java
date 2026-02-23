package com.referralbridge.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "employee_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private String company;

    @Column(nullable = false)
    private String designation;

    private String department;

    private Integer yearsOfExperience;

    private String linkedinUrl;

    private String workEmail; // company email for verification

    @Column(nullable = false)
    @Builder.Default
    private boolean verified = false; // verified employee via work email

    @Column(nullable = false)
    @Builder.Default
    private boolean willingToRefer = true;

    @Builder.Default
    private Integer maxReferralsPerMonth = 3;

    @Builder.Default
    private Integer referralsUsedThisMonth = 0;

    private LocalDateTime referralCountResetDate;

    @ElementCollection
    @CollectionTable(name = "employee_referring_roles", joinColumns = @JoinColumn(name = "employee_id"))
    @Column(name = "role")
    private List<String> rolesWillingToReferFor;

    private String bio;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean hasReferralSlotAvailable() {
        return willingToRefer && referralsUsedThisMonth < maxReferralsPerMonth;
    }
}
