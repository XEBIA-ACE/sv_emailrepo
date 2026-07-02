package com.usermanagement.emailverification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationEmail(String toEmail, String verificationCode, int expiryMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Your Login Verification Code");
        message.setText(buildEmailBody(verificationCode, expiryMinutes));
        message.setFrom("noreply@usermanagement.com");

        mailSender.send(message);
        logger.info("Verification email sent to: {}", toEmail);
    }

    private String buildEmailBody(String code, int expiryMinutes) {
        return String.format(
                "Your verification code is: %s%n%n"
                        + "This code will expire in %d minutes.%n%n"
                        + "If you did not attempt to log in, please ignore this email "
                        + "or contact support if you believe your account has been compromised.%n%n"
                        + "Do not share this code with anyone.",
                code, expiryMinutes
        );
    }
}
