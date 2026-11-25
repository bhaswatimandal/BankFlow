
package com.bankflow.transaction.security;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class CustomerAuthorizationService {

    public String getAuthenticatedRole() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authenticated user information is unavailable");
        }

        String role = jwtAuth.getToken().getClaimAsString("role");

        if (role == null || role.isBlank()) {
            throw new AccessDeniedException(
                    "User role is unavailable in access token");
        }

        return role;
    }

    public UUID getAuthenticatedCustomerId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authenticated customer information is unavailable");
        }

        String customerId =
                jwtAuth.getToken().getClaimAsString("customerId");

        try {
            if (customerId == null || customerId.isBlank()) {
                throw new IllegalArgumentException();
            }

            return UUID.fromString(customerId);

        } catch (IllegalArgumentException exception) {
            throw new AccessDeniedException(
                    "Invalid customer identity in access token");
        }
    }

    public void validateCustomerOwnership(UUID requestedCustomerId) {

        if (requestedCustomerId == null
                || !getAuthenticatedCustomerId()
                        .equals(requestedCustomerId)) {

            throw new AccessDeniedException(
                    "You are not authorized to access this customer's data");
        }
    }
}
