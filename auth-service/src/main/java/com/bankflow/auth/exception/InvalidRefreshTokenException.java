package com.bankflow.auth.exception;

@SuppressWarnings("serial")
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}