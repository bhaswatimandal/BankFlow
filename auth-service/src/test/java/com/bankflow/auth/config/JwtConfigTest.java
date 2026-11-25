
package com.bankflow.auth.config;

import com.bankflow.auth.utils.AuthConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private String validSecret;

    @BeforeEach
    void setUp() {

        byte[] secretBytes = new byte[32];

        for (int i = 0; i < secretBytes.length; i++) {
            secretBytes[i] = (byte) (i + 1);
        }

        validSecret = Base64.getEncoder()
                .encodeToString(secretBytes);
    }

    @Test
    void shouldThrowExceptionWhenSecretIsTooShort() {

        String shortSecret = Base64.getEncoder()
                .encodeToString(new byte[16]);

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(shortSecret)
        );
    }

    @Test
    void shouldThrowExceptionWhenSecretIsInvalidBase64() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig("invalid-base64!!!")
        );
    }

    @Test
    void shouldCreateJwtEncoderSuccessfully() {

        JwtConfig jwtConfig = new JwtConfig(validSecret);

        JwtEncoder encoder = jwtConfig.jwtEncoder();

        assertNotNull(encoder);
    }

    @Test
    void shouldCreateJwtDecoderSuccessfully() {

        JwtConfig jwtConfig = new JwtConfig(validSecret);

        JwtDecoder decoder = jwtConfig.jwtDecoder();

        assertNotNull(decoder);
    }

    @Test
    void shouldEncodeAndDecodeValidTokenSuccessfully() {

        JwtConfig jwtConfig = new JwtConfig(validSecret);

        JwtEncoder encoder = jwtConfig.jwtEncoder();
        JwtDecoder decoder = jwtConfig.jwtDecoder();

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(AuthConstants.JWT_ISSUER)
                .subject("test-user")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("role", "CUSTOMER")
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        Jwt decodedJwt = decoder.decode(token);

        assertNotNull(decodedJwt);
        assertEquals("test-user", decodedJwt.getSubject());
        assertEquals(
                "CUSTOMER",
                decodedJwt.getClaimAsString("role")
        );
        assertEquals(
                AuthConstants.JWT_ISSUER,
                decodedJwt.getClaims().get("iss")
        );
    }

    @Test
    void shouldRejectTokenWithInvalidIssuer() {

        JwtConfig jwtConfig = new JwtConfig(validSecret);

        JwtEncoder encoder = jwtConfig.jwtEncoder();
        JwtDecoder decoder = jwtConfig.jwtDecoder();

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("invalid-issuer")
                .subject("test-user")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(
                Exception.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectExpiredToken() {

        JwtConfig jwtConfig = new JwtConfig(validSecret);

        JwtEncoder encoder = jwtConfig.jwtEncoder();
        JwtDecoder decoder = jwtConfig.jwtDecoder();

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(AuthConstants.JWT_ISSUER)
                .subject("test-user")
                .issuedAt(now.minusSeconds(600))
                .expiresAt(now.minusSeconds(300))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(
                Exception.class,
                () -> decoder.decode(token)
        );
    }
}
