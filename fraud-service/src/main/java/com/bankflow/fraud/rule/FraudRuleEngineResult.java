package com.bankflow.fraud.rule;

import com.bankflow.fraud.enums.FraudDecision;

import java.util.List;

public class FraudRuleEngineResult {

    private final FraudDecision decision;

    private final int riskScore;

    private final List<String> triggeredRules;

    public FraudRuleEngineResult(
            FraudDecision decision,
            int riskScore,
            List<String> triggeredRules) {

        this.decision = decision;
        this.riskScore = riskScore;
        this.triggeredRules = triggeredRules;
    }

    public FraudDecision getDecision() {
        return decision;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public List<String> getTriggeredRules() {
        return triggeredRules;
    }
}