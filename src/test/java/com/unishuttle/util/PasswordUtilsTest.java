package com.unishuttle.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilsTest {

    @Test
    void shouldGenerateSha256Hash() {

        String hash = PasswordUtils.hashPassword("student123");

        assertEquals(
            "703b0a3d6ad75b649a28adde7d83c6251da457549263bc7ff45ec709b0a8448b",
            hash
        );
    }

    @Test
    void shouldVerifyCorrectPassword() {

        String hash = PasswordUtils.hashPassword("student123");

        assertTrue(
            PasswordUtils.verifyPassword("student123", hash)
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String hash = PasswordUtils.hashPassword("student123");

        assertFalse(
            PasswordUtils.verifyPassword("wrongpassword", hash)
        );
    }

    @Test
    void shouldRejectNullPassword() {

        assertFalse(
            PasswordUtils.verifyPassword(null, "someHash")
        );
    }
}