package com.hirecentive.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmailNormalizerTest {

    @Test
    void shouldTrimWhitespaceAndConvertToLowercase() {
        // Arrange
        String input = "  STUDENT@GIET.EDU  ";

        // Act
        String normalized = EmailNormalizer.normalize(input);

        // Assert
        assertEquals("student@giet.edu", normalized);
    }

    @Test
    void shouldReturnNullWhenInputIsNull() {
        assertNull(EmailNormalizer.normalize(null));
    }

    @Test
    void shouldReturnUnchangedEmailWhenAlreadyNormalized() {
        assertEquals(
                "student@giet.edu",
                EmailNormalizer.normalize("student@giet.edu")
        );
    }
}
