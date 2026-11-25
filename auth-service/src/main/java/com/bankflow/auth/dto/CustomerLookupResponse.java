package com.bankflow.auth.dto;

import java.util.UUID;

public class CustomerLookupResponse {

    private final UUID customerId;
    private final String customerName;

    public CustomerLookupResponse(
            UUID customerId,
            String customerName) {
        this.customerId = customerId;
        this.customerName = customerName;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }
}