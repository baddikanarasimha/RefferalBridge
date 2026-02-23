package com.referralbridge.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "job_seeker_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobSeekerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    private ExperienceLevel experienceLevel;

    private Integer yearsOfExperience;

    private String currentLocation;

    private String resumeUrl; // S3 URL

    private String linkedinUrl;

    private String portfolioUrl;

    private String summary;

    @ElementCollection
    @CollectionTable(name = "job_seeker_skills", joinColumns = @JoinColumn(name = "job_seeker_id"))
    @Column(name = "skill")
    private List<String> skills;

    @ElementCollection
    @CollectionTable(name = "job_seeker_target_roles", joinColumns = @JoinColumn(name = "job_seeker_id"))
    @Column(name = "role")
    private List<String> targetRoles;

    @ElementCollection
    @CollectionTable(name = "job_seeker_target_companies", joinColumns = @JoinColumn(name = "job_seeker_id"))
    @Column(name = "company")
    private List<String> targetCompanies;

    private String currentCompany;

    private String currentRole;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum ExperienceLevel {
        FRESHER, JUNIOR, MID_LEVEL, SENIOR, LEAD
    }
}
