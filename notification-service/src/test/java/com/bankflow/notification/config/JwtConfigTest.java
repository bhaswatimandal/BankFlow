
package com.bankflow.notification.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private static final String VALID_SECRET =
            Base64.getEncoder().encodeToString(
                    "01234567890123456789012345678901".getBytes());

    @Test
    void shouldCreateJwtDecoderWithValidSecret() {
        JwtConfig config = new JwtConfig(VALID_SECRET);

        JwtDecoder decoder = config.jwtDecoder();

        assertNotNull(decoder);
    }

    @Test
    void shouldRejectInvalidBase64Secret() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig("invalid-base64-secret"));
    }

    @Test
    void shouldRejectSecretShorterThan32Bytes() {
        String shortSecret = Base64.getEncoder()
                .encodeToString("short-secret".getBytes());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(shortSecret));

        assertEquals(
                "JWT secret must contain at least 32 decoded bytes",
                exception.getMessage());
    }
}
