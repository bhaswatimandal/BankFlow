package com.bankflow.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.UUID;

public class FraudEvaluationRequest {

    @NotNull(message = "Transaction ID must not be null")
    private UUID transactionId;

    @NotNull(message = "Source account ID must not be null")
    private UUID sourceAccountId;

    @NotNull(message = "Destination account ID must not be null")
    private UUID destinationAccountId;

    @NotNull(message = "Customer ID must not be null")
    private UUID customerId;

    @NotNull(message = "Amount must not be null")
    @DecimalMin(
            value = "0.01",
            message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Currency must not be null")
    @Pattern(
            regexp = "^[A-Z]{3}$",
            message = "Currency must be a valid 3-letter uppercase code")
    private String currency;

    @NotNull(message = "Transaction type must not be null")
    private String transactionType;

    public FraudEvaluationRequest() {
        // Default constructor for JSON deserialization
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public UUID getSourceAccountId() {
        return sourceAccountId;
    }

    public void setSourceAccountId(UUID sourceAccountId) {
        this.sourceAccountId = sourceAccountId;
    }

    public UUID getDestinationAccountId() {
        return destinationAccountId;
    }

    public void setDestinationAccountId(UUID destinationAccountId) {
        this.destinationAccountId = destinationAccountId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }
}