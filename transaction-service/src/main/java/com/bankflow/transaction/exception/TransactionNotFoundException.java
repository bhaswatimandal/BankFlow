package com.bankflow.transaction.exception;

@SuppressWarnings("serial")
public class TransactionNotFoundException extends RuntimeException {

    public TransactionNotFoundException(String message) {
        super(message);
    }
}