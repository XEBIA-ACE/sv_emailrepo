package com.usermanagement.emailverification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.usermanagement.emailverification.model.CodeValidationRequest;
import com.usermanagement.emailverification.model.VerificationRequest;
import com.usermanagement.emailverification.model.VerificationResponse;
import com.usermanagement.emailverification.service.VerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VerificationController.class)
class VerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VerificationService verificationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sendVerificationCode_shouldReturnSuccessResponse() throws Exception {
        VerificationRequest request = new VerificationRequest("user@example.com");
        VerificationResponse expectedResponse = new VerificationResponse(
                "Verification code sent successfully",
                "user@example.com",
                LocalDateTime.now().plusMinutes(5),
                true
        );

        when(verificationService.sendVerificationCode("user@example.com")).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/verification/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Verification code sent successfully"))
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void sendVerificationCode_shouldReturnBadRequestForInvalidEmail() throws Exception {
        VerificationRequest request = new VerificationRequest("invalid-email");

        mockMvc.perform(post("/api/auth/verification/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendVerificationCode_shouldReturnBadRequestForEmptyEmail() throws Exception {
        VerificationRequest request = new VerificationRequest("");

        mockMvc.perform(post("/api/auth/verification/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validateCode_shouldReturnSuccessForValidCode() throws Exception {
        CodeValidationRequest request = new CodeValidationRequest("user@example.com", "123456");
        VerificationResponse expectedResponse = new VerificationResponse(
                "Verification successful", "user@example.com", null, true);

        when(verificationService.validateCode("user@example.com", "123456")).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/verification/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Verification successful"));
    }

    @Test
    void validateCode_shouldReturnBadRequestForInvalidCode() throws Exception {
        CodeValidationRequest request = new CodeValidationRequest("user@example.com", "999999");
        VerificationResponse expectedResponse = new VerificationResponse(
                "Invalid verification code. 2 attempts remaining.",
                "user@example.com",
                LocalDateTime.now().plusMinutes(5),
                false
        );

        when(verificationService.validateCode("user@example.com", "999999")).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/verification/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void resendVerificationCode_shouldReturnSuccessResponse() throws Exception {
        VerificationRequest request = new VerificationRequest("user@example.com");
        VerificationResponse expectedResponse = new VerificationResponse(
                "New verification code sent successfully. Previous code has been invalidated.",
                "user@example.com",
                LocalDateTime.now().plusMinutes(5),
                true
        );

        when(verificationService.resendVerificationCode("user@example.com")).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/verification/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("New verification code sent successfully. Previous code has been invalidated."))
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void resendVerificationCode_shouldReturnTooManyRequestsWhenCooldownActive() throws Exception {
        VerificationRequest request = new VerificationRequest("user@example.com");
        VerificationResponse expectedResponse = new VerificationResponse(
                "Please wait 50 seconds before requesting a new code.",
                "user@example.com",
                LocalDateTime.now().plusMinutes(5),
                false
        );

        when(verificationService.resendVerificationCode("user@example.com")).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/verification/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Please wait 50 seconds before requesting a new code."));
    }

    @Test
    void resendVerificationCode_shouldReturnBadRequestForInvalidEmail() throws Exception {
        VerificationRequest request = new VerificationRequest("invalid-email");

        mockMvc.perform(post("/api/auth/verification/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validateCode_shouldReturnBadRequestForMissingCode() throws Exception {
        CodeValidationRequest request = new CodeValidationRequest("user@example.com", "");

        mockMvc.perform(post("/api/auth/verification/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
