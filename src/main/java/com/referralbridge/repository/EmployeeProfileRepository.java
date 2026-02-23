package com.referralbridge.repository;

import com.referralbridge.entity.EmployeeProfile;
import com.referralbridge.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeProfileRepository extends JpaRepository<EmployeeProfile, Long> {
    Optional<EmployeeProfile> findByUser(User user);
    Optional<EmployeeProfile> findByUserId(Long userId);

    @Query("SELECT e FROM EmployeeProfile e WHERE e.company = :company AND e.willingToRefer = true AND e.verified = true")
    List<EmployeeProfile> findWillingReferrersAtCompany(@Param("company") String company);

    @Query("SELECT e FROM EmployeeProfile e WHERE LOWER(e.company) LIKE LOWER(CONCAT('%', :company, '%')) AND e.willingToRefer = true")
    Page<EmployeeProfile> searchByCompany(@Param("company") String company, Pageable pageable);

    @Query("SELECT DISTINCT e.company FROM EmployeeProfile e WHERE e.willingToRefer = true ORDER BY e.company")
    List<String> findAllCompaniesWithWillingReferrers();

    boolean existsByUserIdAndVerifiedTrue(Long userId);
}
