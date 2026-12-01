package com.weddingphotofinder.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordHashGeneratorTest {

    @Test
    void generatePasswordHash() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String password = "Admin@12345";

        String hash = encoder.encode(password);

        System.out.println("Generated BCrypt Hash: " + hash);

        System.out.println(
                "Password Match: " +
                        encoder.matches(password, hash)
        );
    }
}