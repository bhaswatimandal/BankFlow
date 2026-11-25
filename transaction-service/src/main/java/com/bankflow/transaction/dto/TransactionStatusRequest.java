package com.bankflow.transaction.dto;

import com.bankflow.transaction.enums.TransactionStatus;
import jakarta.validation.constraints.NotNull;

public class TransactionStatusRequest {

    @NotNull(message = "Transaction status is required")
    private TransactionStatus status;

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }
}