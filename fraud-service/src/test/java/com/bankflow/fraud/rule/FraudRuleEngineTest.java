package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.enums.FraudDecision;
import com.bankflow.fraud.utils.FraudConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FraudRuleEngineTest {

    private FraudRulesProperties fraudRulesProperties;

    private FraudRule highAmountRule;

    private FraudRule velocityRule;

    private FraudRuleEngine fraudRuleEngine;

    @BeforeEach
    void setUp() {

        fraudRulesProperties =
                new FraudRulesProperties();

        FraudRulesProperties.Risk risk =
                new FraudRulesProperties.Risk();

        risk.setReviewThreshold(30);
        risk.setBlockThreshold(70);

        fraudRulesProperties.setRisk(risk);

        highAmountRule =
                mock(FraudRule.class);

        velocityRule =
                mock(FraudRule.class);

        fraudRuleEngine =
                new FraudRuleEngine(
                        List.of(
                                highAmountRule,
                                velocityRule),
                        fraudRulesProperties);
    }

    @Test
    void shouldApproveWhenNoRuleIsTriggered() {

        FraudEvaluationRequest request =
                createRequest();

        when(highAmountRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                false,
                                0,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_AMOUNT));

        when(velocityRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                false,
                                0,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_VELOCITY));

        FraudRuleEngineResult result =
                fraudRuleEngine.evaluate(request);

        assertEquals(
                FraudDecision.APPROVE,
                result.getDecision());

        assertEquals(
                0,
                result.getRiskScore());

        assertEquals(
                0,
                result.getTriggeredRules().size());
    }

    @Test
    void shouldReturnReviewWhenRiskScoreIsWithinReviewRange() {

        FraudEvaluationRequest request =
                createRequest();

        when(highAmountRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                true,
                                30,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_AMOUNT));

        when(velocityRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                false,
                                0,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_VELOCITY));

        FraudRuleEngineResult result =
                fraudRuleEngine.evaluate(request);

        assertEquals(
                FraudDecision.REVIEW,
                result.getDecision());

        assertEquals(
                30,
                result.getRiskScore());

        assertEquals(
                List.of(
                        FraudConstants
                                .RULE_HIGH_TRANSACTION_AMOUNT),
                result.getTriggeredRules());
    }

    @Test
    void shouldReturnBlockWhenRiskScoreReachesBlockThreshold() {

        FraudEvaluationRequest request =
                createRequest();

        when(highAmountRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                true,
                                30,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_AMOUNT));

        when(velocityRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                true,
                                40,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_VELOCITY));

        FraudRuleEngineResult result =
                fraudRuleEngine.evaluate(request);

        assertEquals(
                FraudDecision.BLOCK,
                result.getDecision());

        assertEquals(
                70,
                result.getRiskScore());

        assertEquals(
                2,
                result.getTriggeredRules().size());
    }

    @Test
    void shouldIgnoreNullRuleResult() {

        FraudEvaluationRequest request =
                createRequest();

        when(highAmountRule.evaluate(request))
                .thenReturn(null);

        when(velocityRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                true,
                                40,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_VELOCITY));

        FraudRuleEngineResult result =
                fraudRuleEngine.evaluate(request);

        assertEquals(
                FraudDecision.REVIEW,
                result.getDecision());

        assertEquals(
                40,
                result.getRiskScore());

        assertEquals(
                1,
                result.getTriggeredRules().size());
    }

    @Test
    void shouldUseHighestDecisionThresholdFirst() {

        FraudEvaluationRequest request =
                createRequest();

        when(highAmountRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                true,
                                80,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_AMOUNT));

        when(velocityRule.evaluate(request))
                .thenReturn(
                        new FraudRuleResult(
                                false,
                                0,
                                FraudConstants
                                        .RULE_HIGH_TRANSACTION_VELOCITY));

        FraudRuleEngineResult result =
                fraudRuleEngine.evaluate(request);

        assertEquals(
                FraudDecision.BLOCK,
                result.getDecision());

        assertEquals(
                80,
                result.getRiskScore());
    }

    private FraudEvaluationRequest createRequest() {

        FraudEvaluationRequest request =
                new FraudEvaluationRequest();

        request.setTransactionId(
                UUID.randomUUID());

        request.setSourceAccountId(
                UUID.randomUUID());

        request.setDestinationAccountId(
                UUID.randomUUID());

        request.setCustomerId(
                UUID.randomUUID());

        request.setAmount(
                new BigDecimal("50000"));

        request.setCurrency("INR");

        request.setTransactionType(
                "TRANSFER");

        return request;
    }
}