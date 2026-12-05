package com.scholarshipguide.repo;

import com.scholarshipguide.model.OtpToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    long countByEmailAndCreatedAtAfter(String email, LocalDateTime after);

    Optional<OtpToken> findFirstByEmailAndUsedFalseOrderByCreatedAtDesc(String email);
}
