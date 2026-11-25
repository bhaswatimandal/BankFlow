package com.bankflow.fraud.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler globalExceptionHandler;

    private HttpServletRequest request;

    @BeforeEach
    void setUp() {

        globalExceptionHandler =
                new GlobalExceptionHandler();

        request =
                mock(HttpServletRequest.class);

        when(request.getRequestURI())
                .thenReturn("/api/v1/fraud/evaluate");
    }

    @Test
    void shouldReturnBadRequestForValidationException() {

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        BindingResult bindingResult =
                mock(BindingResult.class);

        FieldError fieldError =
                new FieldError(
                        "fraudEvaluationRequest",
                        "amount",
                        "Amount must be greater than zero");

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        when(bindingResult.getFieldErrors())
                .thenReturn(List.of(fieldError));

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler.handleValidationException(
                        exception,
                        request);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                400,
                response.getBody().getStatus());

        assertEquals(
                "Bad Request",
                response.getBody().getError());

        assertEquals(
                "amount: Amount must be greater than zero",
                response.getBody().getMessage());

        assertEquals(
                "/api/v1/fraud/evaluate",
                response.getBody().getPath());

        assertNotNull(
                response.getBody().getTimestamp());
    }

    @Test
    void shouldReturnBadRequestForIllegalArgumentException() {

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        "Fraud evaluation request must not be null");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler.handleIllegalArgumentException(
                        exception,
                        request);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                400,
                response.getBody().getStatus());

        assertEquals(
                "Bad Request",
                response.getBody().getError());

        assertEquals(
                "Fraud evaluation request must not be null",
                response.getBody().getMessage());

        assertEquals(
                "/api/v1/fraud/evaluate",
                response.getBody().getPath());
    }

    @Test
    void shouldReturnInternalServerErrorForFraudEvaluationException() {

        FraudEvaluationException exception =
                new FraudEvaluationException(
                        "Failed to evaluate transaction for fraud");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler.handleFraudEvaluationException(
                        exception,
                        request);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                500,
                response.getBody().getStatus());

        assertEquals(
                "Internal Server Error",
                response.getBody().getError());

        assertEquals(
                "Failed to evaluate transaction for fraud",
                response.getBody().getMessage());

        assertEquals(
                "/api/v1/fraud/evaluate",
                response.getBody().getPath());
    }

    @Test
    void shouldReturnInternalServerErrorForUnexpectedException() {

        Exception exception =
                new RuntimeException(
                        "Unexpected database failure");

        ResponseEntity<ErrorResponse> response =
                globalExceptionHandler.handleGenericException(
                        exception,
                        request);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                500,
                response.getBody().getStatus());

        assertEquals(
                "Internal Server Error",
                response.getBody().getError());

        assertEquals(
                "An unexpected error occurred",
                response.getBody().getMessage());

        assertEquals(
                "/api/v1/fraud/evaluate",
                response.getBody().getPath());
    }
}