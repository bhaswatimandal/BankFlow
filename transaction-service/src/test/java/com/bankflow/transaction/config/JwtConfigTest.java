package com.bankflow.transaction.config;

import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtConfigTest {

    private final JwtConfig jwtConfig =
            new JwtConfig();

    @Test
    void shouldCreateJwtDecoderWithValidSecret() {

        // HS256 requires a sufficiently long secret.
        String secret =
                "BankFlowTransactionServiceJwtSecret2026";

        String encodedSecret =
                Base64.getEncoder().encodeToString(
                        secret.getBytes(StandardCharsets.UTF_8));

        JwtDecoder decoder =
                jwtConfig.jwtDecoder(
                        encodedSecret,
                        "bankflow-auth-service");

        assertNotNull(decoder);
    }

    @Test
    void shouldRejectInvalidBase64Secret() {

        String invalidSecret = "not-valid-base64%%%";

        assertThrows(
                IllegalArgumentException.class,
                () -> jwtConfig.jwtDecoder(
                        invalidSecret,
                        "bankflow-auth-service"));
    }

    @Test
    void shouldRejectEmptyBase64Secret() {

        String emptySecret =
                Base64.getEncoder().encodeToString(
                        new byte[0]);

        assertThrows(
                IllegalArgumentException.class,
                () -> jwtConfig.jwtDecoder(
                        emptySecret,
                        "bankflow-auth-service"));
    }
}