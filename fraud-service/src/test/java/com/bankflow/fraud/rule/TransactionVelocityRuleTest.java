package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.store.TransactionVelocityStore;
import com.bankflow.fraud.utils.FraudConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionVelocityRuleTest {

    private TransactionVelocityStore transactionVelocityStore;

    private FraudRulesProperties fraudRulesProperties;

    private TransactionVelocityRule transactionVelocityRule;

    private UUID sourceAccountId;

    @BeforeEach
    void setUp() {

        transactionVelocityStore =
                mock(TransactionVelocityStore.class);

        fraudRulesProperties =
                new FraudRulesProperties();

        FraudRulesProperties.Velocity velocity =
                new FraudRulesProperties.Velocity();

        velocity.setMaxTransactions(5);
        velocity.setWindowSeconds(60);
        velocity.setRiskScore(40);

        fraudRulesProperties.setVelocity(
                velocity);

        transactionVelocityRule =
                new TransactionVelocityRule(
                        transactionVelocityStore,
                        fraudRulesProperties);

        sourceAccountId =
                UUID.randomUUID();
    }

    @Test
    void shouldTriggerWhenTransactionCountExceedsLimit() {

        FraudEvaluationRequest request =
                createRequest();

        when(transactionVelocityStore
                .incrementTransactionCount(
                        sourceAccountId))
                .thenReturn(6L);

        FraudRuleResult result =
                transactionVelocityRule.evaluate(
                        request);

        assertTrue(
                result.isTriggered());

        assertEquals(
                40,
                result.getRiskScore());

        assertEquals(
                FraudConstants
                        .RULE_HIGH_TRANSACTION_VELOCITY,
                result.getRuleCode());

        verify(transactionVelocityStore)
                .incrementTransactionCount(
                        sourceAccountId);
    }

    @Test
    void shouldNotTriggerWhenTransactionCountIsWithinLimit() {

        FraudEvaluationRequest request =
                createRequest();

        when(transactionVelocityStore
                .incrementTransactionCount(
                        sourceAccountId))
                .thenReturn(5L);

        FraudRuleResult result =
                transactionVelocityRule.evaluate(
                        request);

        assertFalse(
                result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());

        assertEquals(
                FraudConstants
                        .RULE_HIGH_TRANSACTION_VELOCITY,
                result.getRuleCode());

        verify(transactionVelocityStore)
                .incrementTransactionCount(
                        sourceAccountId);
    }

    @Test
    void shouldNotTriggerForLowerTransactionCount() {

        FraudEvaluationRequest request =
                createRequest();

        when(transactionVelocityStore
                .incrementTransactionCount(
                        sourceAccountId))
                .thenReturn(2L);

        FraudRuleResult result =
                transactionVelocityRule.evaluate(
                        request);

        assertFalse(
                result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());
    }

    @Test
    void shouldNotTriggerWhenRequestIsNull() {

        FraudRuleResult result =
                transactionVelocityRule.evaluate(
                        null);

        assertFalse(
                result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());
    }

    @Test
    void shouldNotTriggerWhenSourceAccountIdIsNull() {

        FraudEvaluationRequest request =
                createRequest();

        request.setSourceAccountId(null);

        FraudRuleResult result =
                transactionVelocityRule.evaluate(
                        request);

        assertFalse(
                result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());
    }

    private FraudEvaluationRequest createRequest() {

        FraudEvaluationRequest request =
                new FraudEvaluationRequest();

        request.setSourceAccountId(
                sourceAccountId);

        return request;
    }
    
    @Test
    void shouldPropagateVelocityStoreFailure() {

        FraudEvaluationRequest request = createRequest();

        when(transactionVelocityStore.incrementTransactionCount(sourceAccountId))
                .thenThrow(new IllegalStateException("Redis unavailable"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> transactionVelocityRule.evaluate(request)
        );

        assertEquals("Redis unavailable", exception.getMessage());
    }
}