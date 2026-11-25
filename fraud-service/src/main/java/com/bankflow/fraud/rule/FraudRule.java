package com.bankflow.fraud.rule;

import com.bankflow.fraud.dto.FraudEvaluationRequest;

public interface FraudRule {

    FraudRuleResult evaluate(
            FraudEvaluationRequest request);
}