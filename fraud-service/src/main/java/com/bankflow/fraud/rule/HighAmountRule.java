package com.bankflow.fraud.rule;

import com.bankflow.fraud.config.FraudRulesProperties;
import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.utils.FraudConstants;
import org.springframework.stereotype.Component;

@Component
public class HighAmountRule implements FraudRule {

    private final FraudRulesProperties fraudRulesProperties;

    public HighAmountRule(
            FraudRulesProperties fraudRulesProperties) {

        this.fraudRulesProperties =
                fraudRulesProperties;
    }

    @Override
    public FraudRuleResult evaluate(
            FraudEvaluationRequest request) {

        if (request == null ||
                request.getAmount() == null) {

            return new FraudRuleResult(
                    false,
                    0,
                    FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT);
        }

        boolean triggered =
                request.getAmount()
                        .compareTo(
                                fraudRulesProperties
                                        .getHighAmount()
                                        .getThreshold())
                        >= 0;

        if (!triggered) {

            return new FraudRuleResult(
                    false,
                    0,
                    FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT);
        }

        return new FraudRuleResult(
                true,
                fraudRulesProperties
                        .getHighAmount()
                        .getRiskScore(),
                FraudConstants.RULE_HIGH_TRANSACTION_AMOUNT);
    }
}