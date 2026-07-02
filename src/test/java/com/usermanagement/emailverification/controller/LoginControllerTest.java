package com.usermanagement.emailverification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.usermanagement.emailverification.model.LoginRequest;
import com.usermanagement.emailverification.model.LoginResponse;
import com.usermanagement.emailverification.service.LoginService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LoginController.class)
class LoginControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LoginService loginService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void login_shouldReturnOk_whenVerificationCodeIsValid() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "password123", "123456", null);
        LoginResponse expectedResponse = new LoginResponse(
                true, "Login successful. Access granted.", "user@example.com", "token-abc-123");

        when(loginService.authenticateWithVerificationCode(
                eq("user@example.com"), eq("password123"), eq("123456"), isNull()))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.message").value("Login successful. Access granted."))
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.accessToken").value("token-abc-123"));
    }

    @Test
    void login_shouldReturnUnauthorized_whenVerificationCodeIsInvalid() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "password123", "999999", null);
        LoginResponse expectedResponse = new LoginResponse(
                false, "Invalid verification code. 2 attempts remaining.", "user@example.com", null);

        when(loginService.authenticateWithVerificationCode(
                eq("user@example.com"), eq("password123"), eq("999999"), isNull()))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.message").value("Invalid verification code. 2 attempts remaining."));
    }

    @Test
    void login_shouldReturnUnauthorized_whenCodeIsExpired() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "password123", "123456", null);
        LoginResponse expectedResponse = new LoginResponse(
                false, "Verification code has expired. Please request a new one.", "user@example.com", null);

        when(loginService.authenticateWithVerificationCode(
                eq("user@example.com"), eq("password123"), eq("123456"), isNull()))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.message").value("Verification code has expired. Please request a new one."));
    }

    @Test
    void login_shouldReturnBadRequest_whenEmailIsMissing() throws Exception {
        LoginRequest request = new LoginRequest("", "password123", "123456", null);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldReturnBadRequest_whenPasswordIsMissing() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "", "123456", null);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldReturnBadRequest_whenVerificationCodeIsMissing() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "password123", "", null);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldReturnBadRequest_whenEmailIsInvalid() throws Exception {
        LoginRequest request = new LoginRequest("invalid-email", "password123", "123456", null);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldReturnUnauthorized_whenCredentialsAreInvalid() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "wrongpassword", "123456", null);
        LoginResponse expectedResponse = new LoginResponse(
                false, "Invalid email or password.", "user@example.com", null);

        when(loginService.authenticateWithVerificationCode(
                eq("user@example.com"), eq("wrongpassword"), eq("123456"), isNull()))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void login_shouldSupportSessionId_forCodeUniqueness() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "password123", "123456", "session-123");
        LoginResponse expectedResponse = new LoginResponse(
                true, "Login successful. Access granted.", "user@example.com", "token-xyz");

        when(loginService.authenticateWithVerificationCode(
                eq("user@example.com"), eq("password123"), eq("123456"), eq("session-123")))
                .thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.accessToken").value("token-xyz"));
    }
}
