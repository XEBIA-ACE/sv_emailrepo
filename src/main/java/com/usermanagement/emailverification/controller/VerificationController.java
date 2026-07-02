package com.usermanagement.emailverification.controller;

import com.usermanagement.emailverification.model.CodeValidationRequest;
import com.usermanagement.emailverification.model.VerificationRequest;
import com.usermanagement.emailverification.model.VerificationResponse;
import com.usermanagement.emailverification.service.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/verification")
public class VerificationController {

    private final VerificationService verificationService;

    public VerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/send")
    public ResponseEntity<VerificationResponse> sendVerificationCode(
            @Valid @RequestBody VerificationRequest request) {
        VerificationResponse response = verificationService.sendVerificationCode(request.getEmail());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend")
    public ResponseEntity<VerificationResponse> resendVerificationCode(
            @Valid @RequestBody VerificationRequest request) {
        VerificationResponse response = verificationService.resendVerificationCode(request.getEmail());

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.status(429).body(response);
    }

    @PostMapping("/validate")
    public ResponseEntity<VerificationResponse> validateCode(
            @Valid @RequestBody CodeValidationRequest request) {
        VerificationResponse response = verificationService.validateCode(
                request.getEmail(), request.getCode());

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.badRequest().body(response);
    }
}
