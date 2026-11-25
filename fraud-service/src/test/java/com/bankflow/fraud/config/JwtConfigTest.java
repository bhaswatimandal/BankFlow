
package com.bankflow.fraud.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private static final String VALID_SECRET =
            Base64.getEncoder().encodeToString(
                    "01234567890123456789012345678901".getBytes()
            );

    private JwtConfig createConfig(String secret, String issuer) {
        JwtConfig config = new JwtConfig();

        ReflectionTestUtils.setField(config, "jwtSecret", secret);
        ReflectionTestUtils.setField(config, "jwtIssuer", issuer);

        return config;
    }

    @Test
    void shouldCreateJwtDecoderWithValidSecret() {
        JwtConfig config = createConfig(VALID_SECRET, "bankflow-auth");

        JwtDecoder decoder = config.jwtDecoder();
        

        assertNotNull(decoder);
    }

    @Test
    void shouldRejectInvalidBase64Secret() {
        JwtConfig config = createConfig(
                "invalid-base64-secret",
                "bankflow-auth"
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                config::jwtDecoder
        );

        assertEquals(
                "JWT_SECRET must contain a valid Base64-encoded secret",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectSecretShorterThan32DecodedBytes() {
        String shortSecret = Base64.getEncoder()
                .encodeToString("short-secret".getBytes());

        JwtConfig config = createConfig(shortSecret, "bankflow-auth");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                config::jwtDecoder
        );

        assertEquals(
                "JWT_SECRET must contain at least 32 decoded bytes",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullSecret() {
        JwtConfig config = createConfig(null, "bankflow-auth");

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                config::jwtDecoder
        );

        assertEquals(
                "JWT_SECRET must not be null or blank",
                exception.getMessage()
        );
    }
}
