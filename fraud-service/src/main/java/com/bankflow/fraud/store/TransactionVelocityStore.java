package com.bankflow.fraud.store;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.utils.FraudConstants;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class TransactionVelocityStore {

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<Long> velocityCounterScript;
    private final FraudRulesProperties fraudRulesProperties;

    public TransactionVelocityStore(
            StringRedisTemplate redisTemplate,
            RedisScript<Long> velocityCounterScript,
            FraudRulesProperties fraudRulesProperties) {

        this.redisTemplate = redisTemplate;
        this.velocityCounterScript = velocityCounterScript;
        this.fraudRulesProperties = fraudRulesProperties;
    }
 
    public long incrementTransactionCount(
            UUID accountId) {

        if (accountId == null) {
            throw new IllegalArgumentException(
                    "Account ID must not be null");
        }

        String key =
                FraudConstants.REDIS_VELOCITY_KEY_PREFIX
                        + accountId;

        long windowSeconds =
                fraudRulesProperties
                        .getVelocity()
                        .getWindowSeconds();

        Long currentCount =
                redisTemplate.execute(
                        velocityCounterScript,
                        List.of(key),
                        String.valueOf(windowSeconds));

        if (currentCount == null) {
            throw new IllegalStateException(
                    "Failed to update fraud velocity counter");
        }

        return currentCount;
    }
}