package com.usermanagement.emailverification.controller;

import com.usermanagement.emailverification.model.VerificationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<VerificationResponse> handleValidationException(
            MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        VerificationResponse response = new VerificationResponse(errors, null, null, false);
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<VerificationResponse> handleMailException(MailException ex) {
        logger.error("Failed to send verification email: {}", ex.getMessage());
        VerificationResponse response = new VerificationResponse(
                "Failed to send verification email. Please try again later.",
                null, null, false);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<VerificationResponse> handleGenericException(Exception ex) {
        logger.error("Unexpected error: {}", ex.getMessage(), ex);
        VerificationResponse response = new VerificationResponse(
                "An unexpected error occurred. Please try again later.",
                null, null, false);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
