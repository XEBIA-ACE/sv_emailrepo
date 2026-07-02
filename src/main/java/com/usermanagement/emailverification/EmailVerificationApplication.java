package com.usermanagement.emailverification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EmailVerificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmailVerificationApplication.class, args);
    }
}
