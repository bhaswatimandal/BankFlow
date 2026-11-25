
package com.bankflow.auth.service;

import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.utils.AuthConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private Jwt encodedJwt;

    private JwtService jwtService;

    private UUID userId;
    private UUID customerId;

    private static final long EXPIRATION_MS = 3600000L;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(jwtEncoder, EXPIRATION_MS);

        userId = UUID.randomUUID();
        customerId = UUID.randomUUID();
    }

    @Test
    void shouldGenerateTokenSuccessfully() {

        AuthUser user = mock(AuthUser.class);

        when(user.getUserId()).thenReturn(userId);
        when(user.getCustomerId()).thenReturn(customerId);
        when(user.getRole()).thenReturn(
                AuthConstants.DEFAULT_CUSTOMER_ROLE);

        when(encodedJwt.getTokenValue())
                .thenReturn("generated-jwt-token");

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(encodedJwt);

        Instant beforeGeneration = Instant.now();

        String token = jwtService.generateToken(user);

        Instant afterGeneration = Instant.now();

        assertEquals("generated-jwt-token", token);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        JwtEncoderParameters parameters = captor.getValue();

        JwtClaimsSet claims = parameters.getClaims();

        assertEquals(
                AuthConstants.JWT_ISSUER,
                claims.getClaims().get("iss"));

        assertEquals(userId.toString(), claims.getSubject());

        assertEquals(
                AuthConstants.DEFAULT_CUSTOMER_ROLE,
                claims.getClaim(AuthConstants.JWT_ROLE_CLAIM));

        assertEquals(
                customerId.toString(),
                claims.getClaim(AuthConstants.JWT_CUSTOMER_ID_CLAIM));

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiresAt());

        assertFalse(claims.getIssuedAt().isBefore(beforeGeneration));
        assertFalse(claims.getIssuedAt().isAfter(afterGeneration));

        assertEquals(
                Duration.ofMillis(EXPIRATION_MS),
                Duration.between(
                        claims.getIssuedAt(),
                        claims.getExpiresAt()));

        assertEquals(
                MacAlgorithm.HS256,
                parameters.getJwsHeader().getAlgorithm());
    }

    @Test
    void shouldGenerateTokenWithoutCustomerIdClaim() {

        AuthUser user = mock(AuthUser.class);

        when(user.getUserId()).thenReturn(userId);
        when(user.getCustomerId()).thenReturn(null);
        when(user.getRole()).thenReturn("ADMIN");

        when(encodedJwt.getTokenValue())
                .thenReturn("admin-jwt-token");

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(encodedJwt);

        String token = jwtService.generateToken(user);

        assertEquals("admin-jwt-token", token);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(JwtEncoderParameters.class);

        verify(jwtEncoder).encode(captor.capture());

        JwtClaimsSet claims = captor.getValue().getClaims();

        assertEquals(userId.toString(), claims.getSubject());

        assertEquals(
                "ADMIN",
                claims.getClaim(AuthConstants.JWT_ROLE_CLAIM));

        assertNull(
                claims.getClaim(AuthConstants.JWT_CUSTOMER_ID_CLAIM));
    }

    @Test
    void shouldPropagateExceptionWhenJwtEncodingFails() {

        AuthUser user = mock(AuthUser.class);

        when(user.getUserId()).thenReturn(userId);
        when(user.getCustomerId()).thenReturn(customerId);
        when(user.getRole()).thenReturn("CUSTOMER");

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenThrow(new IllegalStateException(
                        "JWT encoding failed"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> jwtService.generateToken(user));

        assertEquals("JWT encoding failed", exception.getMessage());
    }
}
