package com.bankflow.auth.exception;

@SuppressWarnings("serial")
public class AccountInactiveException extends RuntimeException {

    public AccountInactiveException(String message) {
        super(message);
    }
}