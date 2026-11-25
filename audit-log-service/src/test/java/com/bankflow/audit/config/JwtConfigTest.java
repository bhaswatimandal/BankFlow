
package com.bankflow.audit.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private JwtConfig jwtConfig;

    private static final String VALID_SECRET =
            Base64.getEncoder().encodeToString(
                    "01234567890123456789012345678901"
                            .getBytes()
            );

    @BeforeEach
    void setUp() {

        jwtConfig = new JwtConfig();

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                VALID_SECRET
        );

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtIssuer",
                "bankflow-auth"
        );
    }

    @Test
    void shouldCreateJwtDecoderWithValidConfiguration() {

        JwtDecoder decoder = jwtConfig.jwtDecoder();

        assertNotNull(decoder);
    }

    @Test
    void shouldRejectInvalidBase64Secret() {

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                "invalid-base64-secret"
        );

        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtDecoder()
        );
    }

    @Test
    void shouldRejectSecretShorterThan32Bytes() {

        String shortSecret = Base64.getEncoder()
                .encodeToString("short-secret".getBytes());

        ReflectionTestUtils.setField(
                jwtConfig,
                "jwtSecret",
                shortSecret
        );

        assertThrows(
                IllegalStateException.class,
                () -> jwtConfig.jwtDecoder()
        );
    }
}
