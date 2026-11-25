package com.bankflow.account.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CustomerAuthorizationServiceTest {

    private CustomerAuthorizationService authorizationService;

    private UUID customerId;

    @BeforeEach
    void setUp() {
        authorizationService = new CustomerAuthorizationService();
        customerId = UUID.randomUUID();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setJwtAuthentication(String customerIdClaim) {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("customerId", customerIdClaim)
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt);

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    // -----------------------------------------
    // GET AUTHENTICATED CUSTOMER ID
    // -----------------------------------------

    @Test
    void shouldReturnAuthenticatedCustomerId() {

        setJwtAuthentication(customerId.toString());

        UUID result =
                authorizationService.getAuthenticatedCustomerId();

        assertEquals(customerId, result);
    }

    @Test
    void shouldThrowExceptionWhenAuthenticationIsNull() {

        SecurityContextHolder.clearContext();

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldThrowExceptionWhenAuthenticationIsNotAuthenticated() {

        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        "user", "password");

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldThrowExceptionWhenAuthenticationIsNotJwt() {

        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "user", "password", java.util.List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdClaimIsMissing() {

    	Jwt jwt = Jwt.withTokenValue("test-token")
    	        .header("alg", "none")
    	        .claim("sub", "test-user")
    	        .build();
        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(jwt));

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdClaimIsBlank() {

        setJwtAuthentication(" ");

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdIsInvalidUuid() {

        setJwtAuthentication("invalid-uuid");

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.getAuthenticatedCustomerId()
        );
    }

    // -----------------------------------------
    // VALIDATE CUSTOMER OWNERSHIP
    // -----------------------------------------

    @Test
    void shouldAllowAccessWhenCustomerOwnsTheResource() {

        setJwtAuthentication(customerId.toString());

        authorizationService.validateCustomerOwnership(customerId);
    }

    @Test
    void shouldDenyAccessWhenCustomerIdDoesNotMatch() {

        setJwtAuthentication(customerId.toString());

        UUID anotherCustomerId = UUID.randomUUID();

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.validateCustomerOwnership(
                        anotherCustomerId)
        );
    }

    @Test
    void shouldDenyAccessWhenRequestedCustomerIdIsNull() {

        setJwtAuthentication(customerId.toString());

        assertThrows(
                AccessDeniedException.class,
                () -> authorizationService.validateCustomerOwnership(null)
        );
    }
}
