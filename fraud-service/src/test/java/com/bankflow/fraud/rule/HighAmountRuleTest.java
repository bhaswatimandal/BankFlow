package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.utils.FraudConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HighAmountRuleTest {

    private HighAmountRule highAmountRule;

    @BeforeEach
    void setUp() {

        FraudRulesProperties properties =
                new FraudRulesProperties();

        FraudRulesProperties.HighAmount highAmount =
                new FraudRulesProperties.HighAmount();

        highAmount.setThreshold(
                new BigDecimal("100000"));

        highAmount.setRiskScore(30);

        properties.setHighAmount(highAmount);

        highAmountRule =
                new HighAmountRule(properties);
    }

    @Test
    void shouldTriggerForHighTransactionAmount() {

        FraudEvaluationRequest request =
                createRequest("150000");

        FraudRuleResult result =
                highAmountRule.evaluate(request);

        assertTrue(result.isTriggered());

        assertEquals(
                30,
                result.getRiskScore());

        assertEquals(
                FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT,
                result.getRuleCode());
    }

    @Test
    void shouldNotTriggerForNormalTransactionAmount() {

        FraudEvaluationRequest request =
                createRequest("50000");

        FraudRuleResult result =
                highAmountRule.evaluate(request);

        assertFalse(result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());

        assertEquals(
                FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT,
                result.getRuleCode());
    }

    @Test
    void shouldTriggerWhenAmountEqualsThreshold() {

        FraudEvaluationRequest request =
                createRequest("100000");

        FraudRuleResult result =
                highAmountRule.evaluate(request);

        assertTrue(result.isTriggered());

        assertEquals(
                30,
                result.getRiskScore());
    }

    @Test
    void shouldNotTriggerWhenRequestIsNull() {

        FraudRuleResult result =
                highAmountRule.evaluate(null);

        assertFalse(result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());

        assertEquals(
                FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT,
                result.getRuleCode());
    }

    @Test
    void shouldNotTriggerWhenAmountIsNull() {

        FraudEvaluationRequest request =
                createRequest("100000");

        request.setAmount(null);

        FraudRuleResult result =
                highAmountRule.evaluate(request);

        assertFalse(result.isTriggered());

        assertEquals(
                0,
                result.getRiskScore());
    }

    private FraudEvaluationRequest createRequest(
            String amount) {

        FraudEvaluationRequest request =
                new FraudEvaluationRequest();

        request.setAmount(
                new BigDecimal(amount));

        return request;
    }
}