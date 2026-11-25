package com.bankflow.customerissue.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CustomerAuthorizationServiceTest {

    private CustomerAuthorizationService authorizationService;

    private UUID customerId;

    @BeforeEach
    void setUp() {
        authorizationService = new CustomerAuthorizationService();
        customerId = UUID.randomUUID();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(String customerIdClaim) {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("customerId", customerIdClaim)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        Collections.emptyList());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @Test
    void shouldReturnAuthenticatedCustomerId() {

        authenticate(customerId.toString());

        UUID result =
                authorizationService.getAuthenticatedCustomerId();

        assertEquals(customerId, result);
    }

    @Test
    void shouldRejectWhenAuthenticationIsMissing() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId());
    }

    @Test
    void shouldRejectWhenAuthenticationIsNotJwtAuthentication() {

        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                "user",
                                "password"));

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId());
    }

    @Test
    void shouldRejectWhenCustomerIdClaimIsMissing() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        Collections.emptyList());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId());
    }

    @Test
    void shouldRejectWhenCustomerIdClaimIsBlank() {

        authenticate(" ");

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId());
    }

    @Test
    void shouldRejectWhenCustomerIdClaimIsInvalid() {

        authenticate("invalid-customer-id");

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId());
    }

    @Test
    void shouldAllowCustomerToAccessOwnData() {

        authenticate(customerId.toString());

        assertDoesNotThrow(
                () -> authorizationService
                        .validateCustomerOwnership(customerId));
    }

    @Test
    void shouldRejectAccessToAnotherCustomersData() {

        authenticate(customerId.toString());

        UUID anotherCustomerId = UUID.randomUUID();

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService
                        .validateCustomerOwnership(anotherCustomerId));
    }

    @Test
    void shouldRejectNullRequestedCustomerId() {

        authenticate(customerId.toString());

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService
                        .validateCustomerOwnership(null));
    }
}