package com.bankflow.transaction.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class AccountAmountRequest {

    private BigDecimal amount;
    private UUID operationId;

    public AccountAmountRequest() {
    }

    public AccountAmountRequest(
            BigDecimal amount,
            UUID operationId) {

        this.amount = amount;
        this.operationId = operationId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public UUID getOperationId() {
        return operationId;
    }

    public void setOperationId(UUID operationId) {
        this.operationId = operationId;
    }
}