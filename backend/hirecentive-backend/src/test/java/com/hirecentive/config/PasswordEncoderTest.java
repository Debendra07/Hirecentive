package com.hirecentive.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordEncoderTest {

    private final PasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    @Test
    void shouldEncodeRawPassword() {

        // Arrange
        String rawPassword = "MySecurePassword123";

        // Act
        String encodedPassword = passwordEncoder.encode(rawPassword);

        // Assert
        assertNotNull(encodedPassword);
        assertNotEquals(rawPassword, encodedPassword);
        assertTrue(passwordEncoder.matches(rawPassword, encodedPassword));
    }

    @Test
    void shouldRejectIncorrectPassword() {

        // Arrange
        String rawPassword = "MySecurePassword123";
        String encodedPassword = passwordEncoder.encode(rawPassword);

        // Act
        boolean result = passwordEncoder.matches(
                "WrongPassword123",
                encodedPassword
        );

        // Assert
        assertFalse(result);
    }

    @Test
    void generateDevelopmentAdminPasswordHash() {

        String rawPassword = "google_derive@123";

        String encodedPassword = passwordEncoder.encode(rawPassword);

        System.out.println("Generated BCrypt hash: " + encodedPassword);
    }
}