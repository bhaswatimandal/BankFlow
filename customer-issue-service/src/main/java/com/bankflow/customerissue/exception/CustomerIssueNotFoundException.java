package com.bankflow.customerissue.exception;

import java.util.UUID;

@SuppressWarnings("serial")
public class CustomerIssueNotFoundException extends RuntimeException {

    public CustomerIssueNotFoundException(String issueNotFoundMessage) {
        super("Customer issue not found with ID: " + issueNotFoundMessage);
    }
}