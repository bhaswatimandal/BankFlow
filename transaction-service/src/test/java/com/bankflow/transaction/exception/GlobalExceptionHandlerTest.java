package com.bankflow.transaction.exception;

import com.bankflow.transaction.dto.ErrorResponse;
import com.bankflow.transaction.utils.TransactionConstants;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import org.springframework.core.MethodParameter;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.MethodNotAllowedException;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler globalExceptionHandler;

    @BeforeEach
    void setUp() {

        globalExceptionHandler =
                new GlobalExceptionHandler();
    }

    // =========================================================
    // Duplicate Transaction
    // =========================================================

    @Test
    void testHandleDuplicateTransaction() {

        DuplicateTransactionException exception =
                new DuplicateTransactionException(
                        "Transaction already exists");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleDuplicateTransaction(
                                exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Transaction Not Found
    // =========================================================

    @Test
    void testHandleTransactionNotFound() {

        TransactionNotFoundException exception =
                new TransactionNotFoundException(
                        TransactionConstants
                                .TRANSACTION_NOT_FOUND_MESSAGE);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleTransactionNotFound(
                                exception);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Illegal Argument
    // =========================================================

    @Test
    void testHandleIllegalArgumentException() {

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        "Invalid transaction");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleIllegalArgumentException(
                                exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Validation Exception
    // =========================================================

    @Test
    void testHandleValidationException() {

        BindingResult bindingResult =
                mock(BindingResult.class);

        FieldError fieldError =
                new FieldError(
                        "transactionRequest",
                        "amount",
                        "Amount must be greater than zero");

        when(bindingResult.getFieldErrors())
                .thenReturn(
                        List.of(fieldError));

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleValidationException(
                                exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Invalid JSON Request
    // =========================================================

    @Test
    void testHandleMessageNotReadable() {

        org.springframework.http.converter
                .HttpMessageNotReadableException exception =
                mock(
                        org.springframework.http.converter
                                .HttpMessageNotReadableException.class);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleMessageNotReadable(
                                exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Data Integrity Violation
    // =========================================================

    @Test
    void testHandleDataIntegrityViolation() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Duplicate key");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleDataIntegrityViolation(
                                exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Database Access Error
    // =========================================================

    @Test
    void testHandleDataAccessException() {

        DataAccessException exception =
                mock(DataAccessException.class);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleDataAccessException(
                                exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Generic Exception
    // =========================================================

    @Test
    void testHandleGenericException() {

        Exception exception =
                new RuntimeException(
                        "Unexpected error");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleGenericException(
                                exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Optimistic Locking Failure
    // =========================================================

    @Test
    void testHandleOptimisticLockingException() {

        org.springframework.orm
                .ObjectOptimisticLockingFailureException exception =
                mock(
                        org.springframework.orm
                                .ObjectOptimisticLockingFailureException.class);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleOptimisticLockingException(
                                exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Account Service - 404
    // =========================================================

    @Test
    void testHandleAccountNotFound() {

    	HttpClientErrorException.NotFound exception =
    	        (HttpClientErrorException.NotFound)
    	                HttpClientErrorException.create(
    	                        HttpStatus.NOT_FOUND,
    	                        "Account not found",
    	                        HttpHeaders.EMPTY,
    	                        new byte[0],
    	                        StandardCharsets.UTF_8);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleAccountNotFound(
                                exception);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode());

        assertNotNull(
                response.getBody());
    }

    // =========================================================
    // Account Service - Unavailable
    // =========================================================

    @Test
    void testHandleAccountServiceUnavailable() {

        ResourceAccessException exception =
                new ResourceAccessException(
                        "Account Service unavailable");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleAccountServiceUnavailable(
                                exception);

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                response.getStatusCode());

        assertNotNull(
                response.getBody());

        assertEquals(
                TransactionConstants
                        .ACCOUNT_SERVICE_UNAVAILABLE_MESSAGE,
                response.getBody().getMessage());
    }

    // =========================================================
    // Circuit Breaker Open
    // =========================================================

    @Test
    void testHandleCircuitBreakerOpen() {

        CallNotPermittedException exception =
                mock(CallNotPermittedException.class);

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler
                        .handleCircuitBreakerOpen(
                                exception);

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                response.getStatusCode());

        assertNotNull(
                response.getBody());

        assertEquals(
                TransactionConstants
                        .ACCOUNT_SERVICE_UNAVAILABLE_MESSAGE,
                response.getBody().getMessage());
    }
}