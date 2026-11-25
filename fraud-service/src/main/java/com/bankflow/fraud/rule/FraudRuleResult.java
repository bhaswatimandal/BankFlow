package com.bankflow.fraud.rule;

public class FraudRuleResult {

    private final boolean triggered;

    private final int riskScore;

    private final String ruleCode;

    public FraudRuleResult(
            boolean triggered,
            int riskScore,
            String ruleCode) {

        this.triggered = triggered;
        this.riskScore = riskScore;
        this.ruleCode = ruleCode;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public String getRuleCode() {
        return ruleCode;
    }
}