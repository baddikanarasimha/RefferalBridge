package com.referralbridge.repository;

import com.referralbridge.entity.ReferralRequest;
import com.referralbridge.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReferralRequestRepository extends JpaRepository<ReferralRequest, Long> {

    Page<ReferralRequest> findByJobSeekerOrderByCreatedAtDesc(User jobSeeker, Pageable pageable);

    Page<ReferralRequest> findByEmployeeOrderByCreatedAtDesc(User employee, Pageable pageable);

    Page<ReferralRequest> findByJobSeekerAndStatusOrderByCreatedAtDesc(
            User jobSeeker, ReferralRequest.Status status, Pageable pageable);

    Page<ReferralRequest> findByEmployeeAndStatusOrderByCreatedAtDesc(
            User employee, ReferralRequest.Status status, Pageable pageable);

    Optional<ReferralRequest> findByJobSeekerAndEmployeeAndTargetCompanyAndStatusIn(
            User jobSeeker, User employee, String company, List<ReferralRequest.Status> statuses);

    boolean existsByJobSeekerAndEmployeeAndTargetCompanyAndStatusIn(
            User jobSeeker, User employee, String company, List<ReferralRequest.Status> statuses);

    @Query("SELECT COUNT(r) FROM ReferralRequest r WHERE r.jobSeeker = :user AND r.status = 'PENDING'")
    long countPendingByJobSeeker(@Param("user") User user);

    @Query("SELECT COUNT(r) FROM ReferralRequest r WHERE r.employee = :user AND r.status = 'PENDING'")
    long countPendingByEmployee(@Param("user") User user);

    // Expire requests older than 7 days
    @Modifying
    @Query("UPDATE ReferralRequest r SET r.status = 'EXPIRED' WHERE r.status = 'PENDING' AND r.createdAt < :expiryDate")
    int expireOldRequests(@Param("expiryDate") LocalDateTime expiryDate);

    // Dashboard stats for employee
    @Query("SELECT COUNT(r) FROM ReferralRequest r WHERE r.employee.id = :employeeId AND r.status = :status")
    long countByEmployeeIdAndStatus(@Param("employeeId") Long employeeId, @Param("status") ReferralRequest.Status status);

    // Dashboard stats for job seeker
    @Query("SELECT COUNT(r) FROM ReferralRequest r WHERE r.jobSeeker.id = :jobSeekerId AND r.status = :status")
    long countByJobSeekerIdAndStatus(@Param("jobSeekerId") Long jobSeekerId, @Param("status") ReferralRequest.Status status);
}
