
package com.bankflow.notification.service;

import com.bankflow.notification.security.CustomerAuthorizationService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CustomerAuthorizationServiceTest {

    private final CustomerAuthorizationService service =
            new CustomerAuthorizationService();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWithCustomerId(String customerId) {

        Map<String, Object> claims = customerId == null
                ? Map.of("role", "CUSTOMER")
                : Map.of("customerId", customerId);

        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "HS256"),
                claims
        );

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @Test
    void shouldReturnAuthenticatedCustomerId() {

        UUID customerId = UUID.randomUUID();

        authenticateWithCustomerId(customerId.toString());

        assertEquals(
                customerId,
                service.getAuthenticatedCustomerId()
        );
    }

    @Test
    void shouldRejectMissingAuthentication() {

        assertThrows(
                AccessDeniedException.class,
                service::getAuthenticatedCustomerId
        );
    }

    @Test
    void shouldRejectMissingCustomerIdClaim() {

        authenticateWithCustomerId(null);

        AccessDeniedException exception = assertThrows(
                AccessDeniedException.class,
                service::getAuthenticatedCustomerId
        );

        assertEquals(
                "Invalid customer identity in access token",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectBlankCustomerIdClaim() {

        authenticateWithCustomerId(" ");

        assertThrows(
                AccessDeniedException.class,
                service::getAuthenticatedCustomerId
        );
    }

    @Test
    void shouldRejectInvalidCustomerIdClaim() {

        authenticateWithCustomerId("not-a-uuid");

        assertThrows(
                AccessDeniedException.class,
                service::getAuthenticatedCustomerId
        );
    }

    @Test
    void shouldAllowMatchingCustomerOwnership() {

        UUID customerId = UUID.randomUUID();

        authenticateWithCustomerId(customerId.toString());

        assertDoesNotThrow(
                () -> service.validateCustomerOwnership(customerId)
        );
    }

    @Test
    void shouldRejectDifferentCustomerOwnership() {

        authenticateWithCustomerId(UUID.randomUUID().toString());

        assertThrows(
                AccessDeniedException.class,
                () -> service.validateCustomerOwnership(UUID.randomUUID())
        );
    }

    @Test
    void shouldRejectNullRequestedCustomerId() {

        authenticateWithCustomerId(UUID.randomUUID().toString());

        assertThrows(
                AccessDeniedException.class,
                () -> service.validateCustomerOwnership(null)
        );
    }
}
