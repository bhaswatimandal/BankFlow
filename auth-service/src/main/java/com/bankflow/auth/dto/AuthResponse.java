package com.bankflow.auth.dto;

import java.util.UUID;

public class AuthResponse {

    private final String accessToken;
    private final String tokenType;
    private final UUID customerId;
    private final String role;

    public AuthResponse(
            String accessToken,
            String tokenType,
            UUID customerId,
            String role) {

        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.customerId = customerId;
        this.role = role;
    }
    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public UUID getCustomerId() {
        return customerId;
    }
	public String getRole() {
		return role;
	}
}