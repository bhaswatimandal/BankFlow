package com.bankflow.customerissue.security;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.utils.CustomerIssueConstants;

@Service
public class CustomerAuthorizationService {

    public UUID getAuthenticatedCustomerId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new AccessDeniedException(
                    "Authenticated customer context is unavailable");
        }

        String customerIdClaim =
        		jwtAuthentication.getToken().getClaimAsString(CustomerIssueConstants.JWT_CUSTOMER_ID_CLAIM);

        if (customerIdClaim == null || customerIdClaim.isBlank()) {
            throw new AccessDeniedException(
                    "Customer ID is missing from the authentication token");
        }

        try {
            return UUID.fromString(customerIdClaim);
        } catch (IllegalArgumentException exception) {
            throw new AccessDeniedException(
                    "Customer ID in the authentication token is invalid");
        }
    }

    public void validateCustomerOwnership(UUID requestedCustomerId) {

        UUID authenticatedCustomerId = getAuthenticatedCustomerId();

        if (requestedCustomerId == null
                || !authenticatedCustomerId.equals(requestedCustomerId)) {
            throw new AccessDeniedException(
                    "You are not authorized to access this customer's data");
        }
    }
}