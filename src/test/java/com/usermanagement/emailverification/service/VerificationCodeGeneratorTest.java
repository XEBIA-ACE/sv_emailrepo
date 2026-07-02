package com.usermanagement.emailverification.service;

import com.usermanagement.emailverification.config.VerificationCodeConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerificationCodeGeneratorTest {

    private VerificationCodeGenerator codeGenerator;

    @BeforeEach
    void setUp() {
        VerificationCodeConfig config = new VerificationCodeConfig();
        config.setLength(6);
        codeGenerator = new VerificationCodeGenerator(config);
    }

    @Test
    void generateCode_shouldReturnCodeOfConfiguredLength() {
        String code = codeGenerator.generateCode();
        assertNotNull(code);
        assertEquals(6, code.length());
    }

    @Test
    void generateCode_shouldReturnNumericCode() {
        String code = codeGenerator.generateCode();
        assertTrue(code.matches("\\d+"));
    }

    @Test
    void generateCode_shouldGenerateUniqueCodesOverMultipleCalls() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            codes.add(codeGenerator.generateCode());
        }
        assertTrue(codes.size() > 1, "Generated codes should have variety");
    }

    @Test
    void generateCode_shouldPadWithLeadingZeros() {
        VerificationCodeConfig config = new VerificationCodeConfig();
        config.setLength(6);
        VerificationCodeGenerator generator = new VerificationCodeGenerator(config);

        for (int i = 0; i < 100; i++) {
            String code = generator.generateCode();
            assertEquals(6, code.length(), "Code should always be 6 characters even with leading zeros");
        }
    }
}
