package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import com.usermanagement.emailverification.model.LoginResponse;
import com.usermanagement.emailverification.model.VerificationCode;
import com.usermanagement.emailverification.model.VerificationStatus;
import com.usermanagement.emailverification.repository.VerificationCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private VerificationCodeRepository verificationCodeRepository;

    private VerificationCodeConfig config;
    private LoginService loginService;

    @BeforeEach
    void setUp() {
        config = new VerificationCodeConfig();
        config.setLength(6);
        config.setExpiryMinutes(5);
        config.setMaxAttempts(3);
        loginService = new LoginService(verificationCodeRepository, config);
    }

    @Test
    void authenticateWithVerificationCode_shouldGrantAccess_whenCodeIsCorrect() {
        String email = "user@example.com";
        String password = "password123";
        String code = "123456";

        VerificationCode verificationCode = new VerificationCode(
                email, code, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, code, null);

        assertTrue(response.isAuthenticated());
        assertEquals("Login successful. Access granted.", response.getMessage());
        assertEquals(email, response.getEmail());
        assertNotNull(response.getAccessToken());
        assertEquals(VerificationStatus.VERIFIED, verificationCode.getStatus());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenCodeIsIncorrect() {
        String email = "user@example.com";
        String password = "password123";
        String correctCode = "123456";
        String wrongCode = "999999";

        VerificationCode verificationCode = new VerificationCode(
                email, correctCode, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, wrongCode, null);

        assertFalse(response.isAuthenticated());
        assertTrue(response.getMessage().contains("Invalid verification code"));
        assertTrue(response.getMessage().contains("2 attempts remaining"));
        assertNull(response.getAccessToken());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenCodeIsExpired() {
        String email = "user@example.com";
        String password = "password123";
        String code = "123456";

        VerificationCode verificationCode = new VerificationCode(
                email, code, LocalDateTime.now().minusMinutes(10), LocalDateTime.now().minusMinutes(5));

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, code, null);

        assertFalse(response.isAuthenticated());
        assertEquals("Verification code has expired. Please request a new one.", response.getMessage());
        assertNull(response.getAccessToken());
        assertEquals(VerificationStatus.EXPIRED, verificationCode.getStatus());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenMaxAttemptsExceeded() {
        String email = "user@example.com";
        String password = "password123";
        String code = "123456";

        VerificationCode verificationCode = new VerificationCode(
                email, code, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));
        verificationCode.setAttempts(3);

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, code, null);

        assertFalse(response.isAuthenticated());
        assertTrue(response.getMessage().contains("Maximum verification attempts exceeded"));
        assertNull(response.getAccessToken());
        assertEquals(VerificationStatus.EXPIRED, verificationCode.getStatus());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenNoPendingCodeExists() {
        String email = "user@example.com";
        String password = "password123";

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.empty());

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, "123456", null);

        assertFalse(response.isAuthenticated());
        assertEquals("No pending verification code found. Please request a new code.", response.getMessage());
        assertNull(response.getAccessToken());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenCredentialsAreInvalid() {
        String email = "user@example.com";
        String password = "";

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, "123456", null);

        assertFalse(response.isAuthenticated());
        assertEquals("Invalid email or password.", response.getMessage());
        assertNull(response.getAccessToken());
    }

    @Test
    void authenticateWithVerificationCode_shouldDenyAccess_whenEmailIsNull() {
        LoginResponse response = loginService.authenticateWithVerificationCode(null, "password", "123456", null);

        assertFalse(response.isAuthenticated());
        assertEquals("Invalid email or password.", response.getMessage());
    }

    @Test
    void authenticateWithVerificationCode_shouldUseSessionId_whenProvided() {
        String email = "user@example.com";
        String password = "password123";
        String code = "123456";
        String sessionId = "session-abc-123";

        VerificationCode verificationCode = new VerificationCode(
                email, code, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5), sessionId);

        when(verificationCodeRepository.findTopByEmailAndSessionIdAndStatusOrderByCreatedAtDesc(
                email, sessionId, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, code, sessionId);

        assertTrue(response.isAuthenticated());
        assertEquals("Login successful. Access granted.", response.getMessage());
        assertNotNull(response.getAccessToken());

        verify(verificationCodeRepository).findTopByEmailAndSessionIdAndStatusOrderByCreatedAtDesc(
                eq(email), eq(sessionId), eq(VerificationStatus.PENDING));
    }

    @Test
    void authenticateWithVerificationCode_shouldTrackAttempts_onMultipleInvalidCodes() {
        String email = "user@example.com";
        String password = "password123";
        String correctCode = "123456";

        VerificationCode verificationCode = new VerificationCode(
                email, correctCode, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));
        verificationCode.setAttempts(1);

        when(verificationCodeRepository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(verificationCodeRepository.save(any(VerificationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoginResponse response = loginService.authenticateWithVerificationCode(email, password, "999999", null);

        assertFalse(response.isAuthenticated());
        assertTrue(response.getMessage().contains("1 attempts remaining"));
        assertEquals(2, verificationCode.getAttempts());
    }
}
