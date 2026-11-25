package com.bankflow.auth.dto;

import java.util.UUID;

public class RegisterResponse {

    private final UUID userId;
    private final UUID customerId;
    private final String email;
    private final String message;

    public RegisterResponse(
            UUID userId,
            UUID customerId,
            String email,
            String message) {
        this.userId = userId;
        this.customerId = customerId;
        this.email = email;
        this.message = message;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getEmail() {
        return email;
    }

    public String getMessage() {
        return message;
    }
}