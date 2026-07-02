package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class VerificationCodeGenerator {

    private final SecureRandom secureRandom = new SecureRandom();
    private final VerificationCodeConfig config;

    public VerificationCodeGenerator(VerificationCodeConfig config) {
        this.config = config;
    }

    public String generateCode() {
        int codeLength = config.getLength();
        int upperBound = (int) Math.pow(10, codeLength);
        int code = secureRandom.nextInt(upperBound);
        return String.format("%0" + codeLength + "d", code);
    }
}
