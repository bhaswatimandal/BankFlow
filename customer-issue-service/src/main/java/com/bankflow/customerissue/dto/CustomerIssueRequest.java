package com.bankflow.customerissue.dto;

import com.bankflow.customerissue.enums.IssueCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class CustomerIssueRequest {

    @NotNull(message = "Customer ID is required")
    private UUID customerId;

    private UUID transactionId;

    @NotNull(message = "Issue category is required")
    private IssueCategory category;

    @NotBlank(message = "Issue description is required")
    @Size(max = 2000, message = "Issue description must not exceed 2000 characters")
    private String description;

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public IssueCategory getCategory() {
        return category;
    }

    public void setCategory(IssueCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}