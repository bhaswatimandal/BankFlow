package com.bankflow.gateway.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;

class RateLimiterConfigTest {

    private final RateLimiterConfig config = new RateLimiterConfig();

    @Test
    void shouldCreateGeneralApiRateLimiter() {
        RedisRateLimiter limiter = config.generalApiRateLimiter();
        assertNotNull(limiter);
    }

    @Test
    void shouldCreateSeparateLoginRateLimiter() {
        RedisRateLimiter general = config.generalApiRateLimiter();
        RedisRateLimiter login = config.loginRateLimiter();

        assertNotNull(login);
        assertNotSame(general, login);
    }
}
