
package com.bankflow.customerissue.config;

import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private String validSecret() {
        return Base64.getEncoder().encodeToString(
                "01234567890123456789012345678901".getBytes());
    }

    @Test
    void constructor_shouldAcceptValidSecret() {
        assertDoesNotThrow(
                () -> new JwtConfig(validSecret(), "bankflow-auth"));
    }

    @Test
    void constructor_shouldRejectSecretShorterThan32DecodedBytes() {
        String shortSecret = Base64.getEncoder().encodeToString(
                "short-secret".getBytes());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(shortSecret, "bankflow-auth"));

        assertEquals(
                "JWT secret must contain at least 32 decoded bytes",
                exception.getMessage());
    }

    @Test
    void jwtDecoder_shouldReturnDecoder() {
        JwtConfig config = new JwtConfig(validSecret(), "bankflow-auth");

        JwtDecoder decoder = config.jwtDecoder();

        assertNotNull(decoder);
    }

    @Test
    void jwtAuthenticationConverter_shouldReturnConverter() {
        JwtConfig config = new JwtConfig(validSecret(), "bankflow-auth");

        JwtAuthenticationConverter converter =
                config.jwtAuthenticationConverter();

        assertNotNull(converter);
    }
}
