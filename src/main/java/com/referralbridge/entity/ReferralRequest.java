package com.referralbridge.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "referral_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReferralRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_seeker_id", nullable = false)
    private User jobSeeker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private User employee;

    @Column(nullable = false)
    private String targetRole;

    @Column(nullable = false)
    private String targetCompany;

    private String jobPostingUrl;

    @Column(nullable = false, length = 1000)
    private String message; // why they want referral

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PENDING;

    private String employeeNote; // employee's response/reason for rejection

    @Column(nullable = false)
    @Builder.Default
    private Double matchScore = 0.0; // computed match score 0-100

    private LocalDateTime respondedAt;
    private LocalDateTime referredAt;
    private LocalDateTime closedAt;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum Status {
        PENDING,      // job seeker sent request, awaiting employee response
        ACCEPTED,     // employee accepted, will refer
        REJECTED,     // employee rejected
        REFERRED,     // employee submitted referral in company system
        HIRED,        // job seeker got hired (reported by either party)
        WITHDRAWN,    // job seeker withdrew request
        EXPIRED       // no response in 7 days
    }
}
