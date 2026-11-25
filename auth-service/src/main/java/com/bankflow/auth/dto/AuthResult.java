package com.bankflow.auth.dto;

public record AuthResult(
        AuthResponse authResponse,
        String refreshToken
) {
}