package com.usermanagement.emailverification.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class CodeValidationRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    @NotBlank(message = "Verification code is required")
    private String code;

    public CodeValidationRequest() {
    }

    public CodeValidationRequest(String email, String code) {
        this.email = email;
        this.code = code;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
