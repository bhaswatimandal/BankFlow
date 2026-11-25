
package com.bankflow.fraud.store;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.utils.FraudConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionVelocityStoreTest {

    private StringRedisTemplate redisTemplate;
    private RedisScript<Long> velocityCounterScript;
    private FraudRulesProperties properties;
    private TransactionVelocityStore store;

    private UUID accountId;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        velocityCounterScript = mock(RedisScript.class);

        properties = new FraudRulesProperties();

        FraudRulesProperties.Velocity velocity =
                new FraudRulesProperties.Velocity();

        velocity.setMaxTransactions(5);
        velocity.setWindowSeconds(60);
        velocity.setRiskScore(40);

        properties.setVelocity(velocity);

        store = new TransactionVelocityStore(
                redisTemplate,
                velocityCounterScript,
                properties
        );

        accountId = UUID.randomUUID();
    }

    @Test
    void shouldIncrementTransactionCount() {
        String key = FraudConstants.REDIS_VELOCITY_KEY_PREFIX + accountId;

        when(redisTemplate.execute(
                eq(velocityCounterScript),
                eq(List.of(key)),
                eq("60")
        )).thenReturn(3L);

        long count = store.incrementTransactionCount(accountId);

        assertEquals(3L, count);

        verify(redisTemplate).execute(
                eq(velocityCounterScript),
                eq(List.of(key)),
                eq("60")
        );
    }

    @Test
    void shouldReturnFirstTransactionCount() {
        String key = FraudConstants.REDIS_VELOCITY_KEY_PREFIX + accountId;

        when(redisTemplate.execute(
                eq(velocityCounterScript),
                eq(List.of(key)),
                eq("60")
        )).thenReturn(1L);

        assertEquals(1L, store.incrementTransactionCount(accountId));
    }

    @Test
    void shouldRejectNullAccountId() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> store.incrementTransactionCount(null)
        );

        assertEquals(
                "Account ID must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void shouldThrowWhenRedisReturnsNull() {
        String key = FraudConstants.REDIS_VELOCITY_KEY_PREFIX + accountId;

        when(redisTemplate.execute(
                eq(velocityCounterScript),
                eq(List.of(key)),
                eq("60")
        )).thenReturn(null);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> store.incrementTransactionCount(accountId)
        );

        assertEquals(
                "Failed to update fraud velocity counter",
                exception.getMessage()
        );
    }

    @Test
    void shouldPropagateRedisFailure() {
        String key = FraudConstants.REDIS_VELOCITY_KEY_PREFIX + accountId;

        when(redisTemplate.execute(
                eq(velocityCounterScript),
                eq(List.of(key)),
                eq("60")
        )).thenThrow(new RuntimeException("Redis unavailable"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> store.incrementTransactionCount(accountId)
        );

        assertEquals("Redis unavailable", exception.getMessage());
    }
}
