
package com.bankflow.auth.dto;

import java.time.Instant;
import java.util.UUID;

public class AdminCustomerResponse {

    private final UUID customerId;
    private final String email;
    private final String status;
    private final Instant createdAt;

    public AdminCustomerResponse(
            UUID customerId,
            String email,
            String status,
            Instant createdAt) {
        this.customerId = customerId;
        this.email = email;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getEmail() {
        return email;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
