package com.bankflow.fraud.exception;

public class FraudEvaluationException extends RuntimeException {

    public FraudEvaluationException(String message) {
        super(message);
    }

    public FraudEvaluationException(String message, Throwable cause) {
        super(message, cause);
    }
}