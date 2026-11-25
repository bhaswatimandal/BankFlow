
package com.bankflow.auth.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordConfigTest {

    private PasswordConfig passwordConfig;

    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordConfig = new PasswordConfig();
        passwordEncoder = passwordConfig.passwordEncoder();
    }

    @Test
    void shouldCreateBCryptPasswordEncoder() {

        assertNotNull(passwordEncoder);
        assertInstanceOf(
                BCryptPasswordEncoder.class,
                passwordEncoder
        );
    }

    @Test
    void shouldEncodePasswordSuccessfully() {

        String rawPassword = "StrongPassword123";

        String encodedPassword =
                passwordEncoder.encode(rawPassword);

        assertNotNull(encodedPassword);
        assertNotEquals(rawPassword, encodedPassword);
        assertTrue(encodedPassword.startsWith("$2"));
    }

    @Test
    void shouldMatchCorrectPassword() {

        String rawPassword = "StrongPassword123";

        String encodedPassword =
                passwordEncoder.encode(rawPassword);

        assertTrue(
                passwordEncoder.matches(
                        rawPassword,
                        encodedPassword
                )
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String encodedPassword =
                passwordEncoder.encode("StrongPassword123");

        assertFalse(
                passwordEncoder.matches(
                        "WrongPassword123",
                        encodedPassword
                )
        );
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {

        String rawPassword = "StrongPassword123";

        String firstHash = passwordEncoder.encode(rawPassword);
        String secondHash = passwordEncoder.encode(rawPassword);

        assertNotEquals(firstHash, secondHash);

        assertTrue(passwordEncoder.matches(rawPassword, firstHash));
        assertTrue(passwordEncoder.matches(rawPassword, secondHash));
    }
}
