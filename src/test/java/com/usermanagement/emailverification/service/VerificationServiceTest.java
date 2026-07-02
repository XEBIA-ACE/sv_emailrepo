package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import com.usermanagement.emailverification.model.VerificationCode;
import com.usermanagement.emailverification.model.VerificationResponse;
import com.usermanagement.emailverification.model.VerificationStatus;
import com.usermanagement.emailverification.repository.VerificationCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    @Mock
    private VerificationCodeRepository repository;

    @Mock
    private VerificationCodeGenerator codeGenerator;

    @Mock
    private EmailService emailService;

    private VerificationCodeConfig config;
    private VerificationService verificationService;

    @BeforeEach
    void setUp() {
        config = new VerificationCodeConfig();
        config.setLength(6);
        config.setExpiryMinutes(5);
        config.setMaxAttempts(3);
        verificationService = new VerificationService(repository, codeGenerator, emailService, config);
    }

    @Test
    void sendVerificationCode_shouldGenerateAndSendCode() {
        String email = "user@example.com";
        String generatedCode = "123456";

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.empty());
        when(codeGenerator.generateCode()).thenReturn(generatedCode);
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        VerificationResponse response = verificationService.sendVerificationCode(email);

        assertTrue(response.isSuccess());
        assertEquals("Verification code sent successfully", response.getMessage());
        assertEquals(email, response.getEmail());
        assertNotNull(response.getExpiresAt());

        verify(emailService).sendVerificationEmail(eq(email), eq(generatedCode), eq(5));
    }

    @Test
    void sendVerificationCode_shouldInvalidateExistingPendingCodes() {
        String email = "user@example.com";
        VerificationCode existingCode = new VerificationCode(
                email, "111111", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(existingCode));
        when(codeGenerator.generateCode()).thenReturn("654321");
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        verificationService.sendVerificationCode(email);

        assertEquals(VerificationStatus.EXPIRED, existingCode.getStatus());
    }

    @Test
    void sendVerificationCode_shouldSetExpiryTime() {
        String email = "user@example.com";
        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.empty());
        when(codeGenerator.generateCode()).thenReturn("123456");
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        VerificationResponse response = verificationService.sendVerificationCode(email);

        assertNotNull(response.getExpiresAt());
        assertTrue(response.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void validateCode_shouldReturnSuccessForValidCode() {
        String email = "user@example.com";
        String code = "123456";
        VerificationCode verificationCode = new VerificationCode(
                email, code, LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VerificationResponse response = verificationService.validateCode(email, code);

        assertTrue(response.isSuccess());
        assertEquals("Verification successful", response.getMessage());
        assertEquals(VerificationStatus.VERIFIED, verificationCode.getStatus());
    }

    @Test
    void validateCode_shouldReturnFailureForInvalidCode() {
        String email = "user@example.com";
        VerificationCode verificationCode = new VerificationCode(
                email, "123456", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VerificationResponse response = verificationService.validateCode(email, "999999");

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Invalid verification code"));
    }

    @Test
    void validateCode_shouldReturnFailureForExpiredCode() {
        String email = "user@example.com";
        VerificationCode verificationCode = new VerificationCode(
                email, "123456", LocalDateTime.now().minusMinutes(10), LocalDateTime.now().minusMinutes(5));

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VerificationResponse response = verificationService.validateCode(email, "123456");

        assertFalse(response.isSuccess());
        assertEquals("Verification code has expired. Please request a new one.", response.getMessage());
        assertEquals(VerificationStatus.EXPIRED, verificationCode.getStatus());
    }

    @Test
    void validateCode_shouldReturnFailureWhenMaxAttemptsExceeded() {
        String email = "user@example.com";
        VerificationCode verificationCode = new VerificationCode(
                email, "123456", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));
        verificationCode.setAttempts(3);

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.of(verificationCode));
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VerificationResponse response = verificationService.validateCode(email, "123456");

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Maximum verification attempts exceeded"));
    }

    @Test
    void validateCode_shouldReturnFailureWhenNoPendingCodeExists() {
        String email = "user@example.com";

        when(repository.findTopByEmailAndStatusOrderByCreatedAtDesc(email, VerificationStatus.PENDING))
                .thenReturn(Optional.empty());

        VerificationResponse response = verificationService.validateCode(email, "123456");

        assertFalse(response.isSuccess());
        assertEquals("No pending verification code found for this email", response.getMessage());
    }

    @Test
    void resendVerificationCode_shouldInvalidateAllPendingCodesAndSendNew() {
        String email = "user@example.com";
        VerificationCode pendingCode1 = new VerificationCode(
                email, "111111", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));
        VerificationCode pendingCode2 = new VerificationCode(
                email, "222222", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(repository.findByEmailAndStatus(email, VerificationStatus.PENDING))
                .thenReturn(List.of(pendingCode1, pendingCode2));
        when(repository.saveAll(any())).thenReturn(List.of(pendingCode1, pendingCode2));
        when(codeGenerator.generateCode()).thenReturn("999999");
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        VerificationResponse response = verificationService.resendVerificationCode(email);

        assertTrue(response.isSuccess());
        assertTrue(response.getMessage().contains("New verification code sent successfully"));
        assertEquals(email, response.getEmail());
        assertNotNull(response.getExpiresAt());
        assertEquals(VerificationStatus.INVALIDATED, pendingCode1.getStatus());
        assertEquals(VerificationStatus.INVALIDATED, pendingCode2.getStatus());

        verify(emailService).sendVerificationEmail(eq(email), eq("999999"), eq(5));
    }

    @Test
    void resendVerificationCode_shouldWorkWhenNoPreviousCodesExist() {
        String email = "user@example.com";

        when(repository.findByEmailAndStatus(email, VerificationStatus.PENDING))
                .thenReturn(List.of());
        when(codeGenerator.generateCode()).thenReturn("123456");
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        VerificationResponse response = verificationService.resendVerificationCode(email);

        assertTrue(response.isSuccess());
        assertTrue(response.getMessage().contains("New verification code sent successfully"));
        assertEquals(email, response.getEmail());
        assertNotNull(response.getExpiresAt());

        verify(emailService).sendVerificationEmail(eq(email), eq("123456"), eq(5));
    }

    @Test
    void resendVerificationCode_shouldInvalidatePreviousCodeImmediately() {
        String email = "user@example.com";
        VerificationCode existingCode = new VerificationCode(
                email, "111111", LocalDateTime.now(), LocalDateTime.now().plusMinutes(5));

        when(repository.findByEmailAndStatus(email, VerificationStatus.PENDING))
                .thenReturn(List.of(existingCode));
        when(repository.saveAll(any())).thenReturn(List.of(existingCode));
        when(codeGenerator.generateCode()).thenReturn("654321");
        when(repository.save(any(VerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(emailService).sendVerificationEmail(anyString(), anyString(), anyInt());

        VerificationResponse response = verificationService.resendVerificationCode(email);

        assertEquals(VerificationStatus.INVALIDATED, existingCode.getStatus());
        assertTrue(response.isSuccess());

        ArgumentCaptor<VerificationCode> captor = ArgumentCaptor.forClass(VerificationCode.class);
        verify(repository).save(captor.capture());
        VerificationCode savedNewCode = captor.getValue();
        assertEquals("654321", savedNewCode.getCode());
        assertEquals(VerificationStatus.PENDING, savedNewCode.getStatus());
    }

    @Test
    void expireOldCodes_shouldMarkExpiredCodesAsExpired() {
        VerificationCode expiredCode = new VerificationCode(
                "user@example.com", "123456",
                LocalDateTime.now().minusMinutes(10), LocalDateTime.now().minusMinutes(5));

        when(repository.findByStatusAndExpiresAtBefore(eq(VerificationStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(expiredCode));
        when(repository.saveAll(any())).thenReturn(List.of(expiredCode));

        verificationService.expireOldCodes();

        assertEquals(VerificationStatus.EXPIRED, expiredCode.getStatus());
    }
}
