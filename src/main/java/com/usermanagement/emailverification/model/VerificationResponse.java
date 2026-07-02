package com.usermanagement.emailverification.model;

import java.time.LocalDateTime;

public class VerificationResponse {

    private String message;
    private String email;
    private LocalDateTime expiresAt;
    private boolean success;

    public VerificationResponse() {
    }

    public VerificationResponse(String message, String email, LocalDateTime expiresAt, boolean success) {
        this.message = message;
        this.email = email;
        this.expiresAt = expiresAt;
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }
}
