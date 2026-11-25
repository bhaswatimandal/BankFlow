package com.bankflow.account.service;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.bankflow.account.utils.AccountConstants;

@Service
public class CustomerAuthorizationService {

    public UUID getAuthenticatedCustomerId() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException(
                    AccountConstants.CUSTOMER_ACCESS_DENIED_MESSAGE);
        }

        String customerId = jwt.getClaimAsString(
                AccountConstants.JWT_CUSTOMER_ID_CLAIM);

        try {
            if (customerId == null || customerId.isBlank()) {
                throw new IllegalArgumentException(
                        "Customer ID claim is missing");
            }

            return UUID.fromString(customerId);

        } catch (IllegalArgumentException exception) {
            throw new AccessDeniedException(
                    AccountConstants.CUSTOMER_ACCESS_DENIED_MESSAGE);
        }
    }

    public void validateCustomerOwnership(UUID requestedCustomerId) {
        UUID authenticatedCustomerId = getAuthenticatedCustomerId();

        if (requestedCustomerId == null
                || !authenticatedCustomerId.equals(requestedCustomerId)) {
            throw new AccessDeniedException(
                    AccountConstants.CUSTOMER_ACCESS_DENIED_MESSAGE);
        }
    }
}