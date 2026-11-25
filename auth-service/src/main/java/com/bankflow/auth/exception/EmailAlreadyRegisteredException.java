package com.bankflow.auth.exception;

@SuppressWarnings("serial")
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String message) {
        super(message);
    }
}