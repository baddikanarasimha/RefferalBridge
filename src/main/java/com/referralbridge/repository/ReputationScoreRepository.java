package com.referralbridge.repository;

import com.referralbridge.entity.ReputationScore;
import com.referralbridge.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReputationScoreRepository extends JpaRepository<ReputationScore, Long> {
    Optional<ReputationScore> findByUser(User user);
    Optional<ReputationScore> findByUserId(Long userId);
}
