
package com.bankflow.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class RateLimiterConfig {

    private static final int REPLENISH_RATE = 5;
    private static final int BURST_CAPACITY = 10;
    private static final int REQUESTED_TOKENS = 1;

    @Bean
    @Primary
    public RedisRateLimiter generalApiRateLimiter() {
        return new RedisRateLimiter(
                REPLENISH_RATE,
                BURST_CAPACITY,
                REQUESTED_TOKENS
        );
    }
    
    @Bean
    public RedisRateLimiter loginRateLimiter() {

        return new RedisRateLimiter(
                1,  // Replenish rate: 1 token per second
                5,  // Burst capacity: 5 tokens
                1   // Each login request consumes 1 token
        );
    }
}
