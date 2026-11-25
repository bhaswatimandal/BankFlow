package com.bankflow.auth.dto;

import com.bankflow.auth.entity.AuthUser;

public record RefreshTokenRotation(
        AuthUser user,
        String refreshToken
) {
}