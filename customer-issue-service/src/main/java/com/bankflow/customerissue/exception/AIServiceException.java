package com.bankflow.customerissue.exception;

@SuppressWarnings("serial")
public class AIServiceException extends RuntimeException {

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}