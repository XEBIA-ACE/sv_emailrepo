package com.usermanagement.emailverification.repository;

import com.usermanagement.emailverification.model.VerificationCode;
import com.usermanagement.emailverification.model.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {

    Optional<VerificationCode> findTopByEmailAndStatusOrderByCreatedAtDesc(String email, VerificationStatus status);

    Optional<VerificationCode> findTopByEmailAndSessionIdAndStatusOrderByCreatedAtDesc(
            String email, String sessionId, VerificationStatus status);

    Optional<VerificationCode> findTopByEmailOrderByCreatedAtDesc(String email);

    List<VerificationCode> findByEmailAndStatus(String email, VerificationStatus status);

    List<VerificationCode> findByStatusAndExpiresAtBefore(VerificationStatus status, LocalDateTime dateTime);

    void deleteByExpiresAtBefore(LocalDateTime dateTime);
}
