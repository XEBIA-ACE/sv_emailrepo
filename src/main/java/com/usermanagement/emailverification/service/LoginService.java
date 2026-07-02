package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import com.usermanagement.emailverification.model.LoginResponse;
import com.usermanagement.emailverification.model.VerificationCode;
import com.usermanagement.emailverification.model.VerificationStatus;
import com.usermanagement.emailverification.repository.VerificationCodeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService {

    private static final Logger logger = LoggerFactory.getLogger(LoginService.class);

    private final VerificationCodeRepository verificationCodeRepository;
    private final VerificationCodeConfig config;

    public LoginService(VerificationCodeRepository verificationCodeRepository,
                        VerificationCodeConfig config) {
        this.verificationCodeRepository = verificationCodeRepository;
        this.config = config;
    }

    @Transactional
    public LoginResponse authenticateWithVerificationCode(String email, String password, String verificationCode, String sessionId) {
        if (!validateCredentials(email, password)) {
            logger.warn("Failed login attempt for email: {}", email);
            return new LoginResponse(false, "Invalid email or password.", email, null);
        }

        return validateVerificationCodeForLogin(email, verificationCode, sessionId);
    }

    @Transactional
    public LoginResponse validateVerificationCodeForLogin(String email, String code, String sessionId) {
        Optional<VerificationCode> optionalCode = findPendingCode(email, sessionId);

        if (optionalCode.isEmpty()) {
            logger.warn("No pending verification code found for email: {} during login", email);
            return new LoginResponse(false, "No pending verification code found. Please request a new code.", email, null);
        }

        VerificationCode verificationCode = optionalCode.get();

        if (verificationCode.isExpired()) {
            verificationCode.setStatus(VerificationStatus.EXPIRED);
            verificationCodeRepository.save(verificationCode);
            logger.info("Verification code expired for email: {} during login", email);
            return new LoginResponse(false, "Verification code has expired. Please request a new one.", email, null);
        }

        if (verificationCode.getAttempts() >= config.getMaxAttempts()) {
            verificationCode.setStatus(VerificationStatus.EXPIRED);
            verificationCodeRepository.save(verificationCode);
            logger.warn("Maximum verification attempts exceeded for email: {} during login", email);
            return new LoginResponse(false, "Maximum verification attempts exceeded. Please request a new code.", email, null);
        }

        verificationCode.incrementAttempts();

        if (!verificationCode.getCode().equals(code)) {
            verificationCodeRepository.save(verificationCode);
            int remainingAttempts = config.getMaxAttempts() - verificationCode.getAttempts();
            logger.info("Invalid verification code attempt for email: {}. {} attempts remaining.", email, remainingAttempts);
            return new LoginResponse(
                    false,
                    String.format("Invalid verification code. %d attempts remaining.", remainingAttempts),
                    email,
                    null
            );
        }

        verificationCode.setStatus(VerificationStatus.VERIFIED);
        verificationCodeRepository.save(verificationCode);

        String accessToken = generateAccessToken(email);
        logger.info("Successful login with email verification for: {}", email);

        return new LoginResponse(true, "Login successful. Access granted.", email, accessToken);
    }

    private Optional<VerificationCode> findPendingCode(String email, String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            return verificationCodeRepository
                    .findTopByEmailAndSessionIdAndStatusOrderByCreatedAtDesc(email, sessionId, VerificationStatus.PENDING);
        }
        return verificationCodeRepository
                .findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING);
    }

    private boolean validateCredentials(String email, String password) {
        return email != null && !email.isBlank() && password != null && !password.isBlank();
    }

    private String generateAccessToken(String email) {
        return UUID.randomUUID().toString();
    }
}
