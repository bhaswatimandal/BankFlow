package com.bankflow.transaction.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class FraudEvaluationResponse {

    private UUID transactionId;

    private String decision;

    private int riskScore;

    private List<String> triggeredRules;

    private Instant evaluatedAt;

    public FraudEvaluationResponse() {
        // Default constructor for JSON deserialization
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public List<String> getTriggeredRules() {
        return triggeredRules;
    }

    public void setTriggeredRules(List<String> triggeredRules) {
        this.triggeredRules = triggeredRules;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public void setEvaluatedAt(Instant evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }
}