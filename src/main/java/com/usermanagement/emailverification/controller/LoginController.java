package com.usermanagement.emailverification.controller;

import com.usermanagement.emailverification.model.LoginRequest;
import com.usermanagement.emailverification.model.LoginResponse;
import com.usermanagement.emailverification.service.LoginService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = loginService.authenticateWithVerificationCode(
                request.getEmail(),
                request.getPassword(),
                request.getVerificationCode(),
                request.getSessionId()
        );

        if (response.isAuthenticated()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }
}
