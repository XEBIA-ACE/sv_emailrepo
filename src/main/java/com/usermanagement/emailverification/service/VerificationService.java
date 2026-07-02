package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import com.usermanagement.emailverification.model.VerificationCode;
import com.usermanagement.emailverification.model.VerificationResponse;
import com.usermanagement.emailverification.model.VerificationStatus;
import com.usermanagement.emailverification.repository.VerificationCodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class VerificationService {

    private static final Logger logger = LoggerFactory.getLogger(VerificationService.class);

    private final VerificationCodeRepository repository;
    private final VerificationCodeGenerator codeGenerator;
    private final EmailService emailService;
    private final VerificationCodeConfig config;

    public VerificationService(VerificationCodeRepository repository,
                               VerificationCodeGenerator codeGenerator,
                               EmailService emailService,
                               VerificationCodeConfig config) {
        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.emailService = emailService;
        this.config = config;
    }

    @Transactional
    public VerificationResponse sendVerificationCode(String email) {
        invalidateExistingCodes(email);

        String code = codeGenerator.generateCode();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(config.getExpiryMinutes());

        VerificationCode verificationCode = new VerificationCode(email, code, now, expiresAt);
        repository.save(verificationCode);

        emailService.sendVerificationEmail(email, code, config.getExpiryMinutes());

        logger.info("Verification code generated and sent for email: {}", email);

        return new VerificationResponse(
                "Verification code sent successfully",
                email,
                expiresAt,
                true
        );
    }

    @Transactional
    public VerificationResponse resendVerificationCode(String email) {
        Optional<VerificationCode> latestCode = repository.findTopByEmailOrderByCreatedAtDesc(email);

        if (latestCode.isPresent()) {
            VerificationCode previous = latestCode.get();
            long secondsSinceLastCode = Duration.between(
                    previous.getCreatedAt(), LocalDateTime.now()).getSeconds();
            if (secondsSinceLastCode < config.getResendCooldownSeconds()) {
                long waitSeconds = config.getResendCooldownSeconds() - secondsSinceLastCode;
                return new VerificationResponse(
                        String.format("Please wait %d seconds before requesting a new code.", waitSeconds),
                        email,
                        previous.getExpiresAt(),
                        false
                );
            }
        }

        invalidateAllPendingCodes(email);

        String code = codeGenerator.generateCode();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(config.getExpiryMinutes());

        VerificationCode verificationCode = new VerificationCode(email, code, now, expiresAt);
        repository.save(verificationCode);

        emailService.sendVerificationEmail(email, code, config.getExpiryMinutes());

        logger.info("Verification code resent for email: {}", email);

        return new VerificationResponse(
                "New verification code sent successfully. Previous code has been invalidated.",
                email,
                expiresAt,
                true
        );
    }

    @Transactional
    public VerificationResponse validateCode(String email, String code) {
        Optional<VerificationCode> optionalCode = repository
                .findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING);

        if (optionalCode.isEmpty()) {
            return new VerificationResponse(
                    "No pending verification code found for this email",
                    email,
                    null,
                    false
            );
        }

        VerificationCode verificationCode = optionalCode.get();

        if (verificationCode.isExpired()) {
            verificationCode.setStatus(VerificationStatus.EXPIRED);
            repository.save(verificationCode);
            return new VerificationResponse(
                    "Verification code has expired. Please request a new one.",
                    email,
                    null,
                    false
            );
        }

        if (verificationCode.getAttempts() >= config.getMaxAttempts()) {
            verificationCode.setStatus(VerificationStatus.EXPIRED);
            repository.save(verificationCode);
            return new VerificationResponse(
                    "Maximum verification attempts exceeded. Please request a new code.",
                    email,
                    null,
                    false
            );
        }

        verificationCode.incrementAttempts();

        if (!verificationCode.getCode().equals(code)) {
            repository.save(verificationCode);
            int remainingAttempts = config.getMaxAttempts() - verificationCode.getAttempts();
            return new VerificationResponse(
                    String.format("Invalid verification code. %d attempts remaining.", remainingAttempts),
                    email,
                    verificationCode.getExpiresAt(),
                    false
            );
        }

        verificationCode.setStatus(VerificationStatus.VERIFIED);
        repository.save(verificationCode);

        return new VerificationResponse(
                "Verification successful",
                email,
                null,
                true
        );
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void expireOldCodes() {
        LocalDateTime now = LocalDateTime.now();
        List<VerificationCode> expiredCodes = repository
                .findByStatusAndExpiresAtBefore(VerificationStatus.PENDING, now);

        for (VerificationCode code : expiredCodes) {
            code.setStatus(VerificationStatus.EXPIRED);
        }

        if (!expiredCodes.isEmpty()) {
            repository.saveAll(expiredCodes);
            logger.info("Expired {} verification codes", expiredCodes.size());
        }
    }

    private void invalidateExistingCodes(String email) {
        Optional<VerificationCode> existingCode = repository
                .findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING);
        existingCode.ifPresent(code -> {
            code.setStatus(VerificationStatus.EXPIRED);
            repository.save(code);
        });
    }

    private void invalidateAllPendingCodes(String email) {
        List<VerificationCode> pendingCodes = repository
                .findByEmailAndStatus(email, VerificationStatus.PENDING);
        for (VerificationCode code : pendingCodes) {
            code.setStatus(VerificationStatus.EXPIRED);
        }
        if (!pendingCodes.isEmpty()) {
            repository.saveAll(pendingCodes);
            logger.info("Invalidated {} pending verification code(s) for email: {}", pendingCodes.size(), email);
        }
    }
}
