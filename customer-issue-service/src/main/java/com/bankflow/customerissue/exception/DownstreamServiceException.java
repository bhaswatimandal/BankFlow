package com.bankflow.customerissue.exception;

public class DownstreamServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DownstreamServiceException(String message) {
        super(message);
    }

    public DownstreamServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}