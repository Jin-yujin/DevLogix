package com.devlogix;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

@org.springframework.test.context.TestPropertySource("classpath:auth-test.properties")
abstract class AuthTestConfig {

    static final byte[] KEY = new SecureRandom().generateSeed(32);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("JWT_SECRET", () -> Base64.getEncoder().encodeToString(KEY));
    }
}
