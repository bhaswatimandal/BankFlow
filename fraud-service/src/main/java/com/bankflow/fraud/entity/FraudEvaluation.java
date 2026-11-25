package com.bankflow.fraud.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "fraud_evaluations",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_fraud_evaluation_transaction",
            columnNames = "transaction_id"
        )
    },
    indexes = {
        @Index(
            name = "idx_fraud_evaluation_transaction",
            columnList = "transaction_id"
        ),
        @Index(
        	    name = "idx_fraud_evaluation_customer",
        	    columnList = "customer_id"
        	)
    }
)
public class FraudEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;
    
    @Column(name = "customer_id", nullable = true, updatable = false)
    private UUID customerId;

    @Column(nullable = false, length = 30)
    private String decision;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Column(name = "triggered_rules", columnDefinition = "JSON")
    private String triggeredRules;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    public FraudEvaluation() {
    }

    public UUID getId() {
        return id;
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

    public String getTriggeredRules() {
        return triggeredRules;
    }

    public void setTriggeredRules(String triggeredRules) {
        this.triggeredRules = triggeredRules;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public void setEvaluatedAt(Instant evaluatedAt) {
        this.evaluatedAt = evaluatedAt;
    }
    
    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }
}