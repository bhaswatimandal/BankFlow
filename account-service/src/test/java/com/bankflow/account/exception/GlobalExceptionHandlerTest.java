package com.bankflow.account.exception;

import com.bankflow.account.utils.AccountConstants;

import org.junit.jupiter.api.Test;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();


    @Test
    void shouldHandleAccountNotFound() {

        AccountNotFoundException exception =
                new AccountNotFoundException(
                        AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE);

        var response =
                handler.handleAccountNotFound(exception);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode());

        assertEquals(
                404,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleIllegalArgumentException() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid value");

        var response =
                handler.handleIllegalArgumentException(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertEquals(
                400,
                response.getBody().getStatus());

        assertEquals(
                "Invalid value",
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleValidationException() {

        MethodArgumentNotValidException exception =
                org.mockito.Mockito.mock(
                        MethodArgumentNotValidException.class);

        var bindingResult =
                org.mockito.Mockito.mock(
                        org.springframework.validation.BindingResult.class);

        var fieldError =
                new org.springframework.validation.FieldError(
                        "accountRequest",
                        "currency",
                        "Currency is required");

        org.mockito.Mockito.when(
                exception.getBindingResult())
                .thenReturn(bindingResult);

        org.mockito.Mockito.when(
                bindingResult.getFieldErrors())
                .thenReturn(
                        java.util.List.of(fieldError));

        var response =
                handler.handleValidationException(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertEquals(
                400,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.VALIDATION_FAILED_MESSAGE,
                response.getBody().getMessage());

        assertEquals(
                "Currency is required",
                response.getBody()
                        .getErrors()
                        .get("currency"));
    }


    @Test
    void shouldHandleMessageNotReadable() {

        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException(
                        "Invalid JSON",
                        null,
                        null);

        var response =
                handler.handleMessageNotReadable(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertEquals(
                AccountConstants.INVALID_REQUEST_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleTypeMismatch() {

        MethodArgumentTypeMismatchException exception =
                new MethodArgumentTypeMismatchException(
                        "invalid",
                        UUID.class,
                        "accountId",
                        null,
                        new IllegalArgumentException());

        var response =
                handler.handleTypeMismatch(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertEquals(
                400,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.INVALID_PARAMETER_MESSAGE
                        + ": accountId",
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleMissingPathVariable() {

        MissingPathVariableException exception =
                new MissingPathVariableException(
                        "accountId",
                        org.springframework.core.MethodParameter.class
                                .cast(null));

        var response =
                handler.handleMissingPathVariable(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode());

        assertEquals(
                AccountConstants.MISSING_PATH_VARIABLE_MESSAGE
                        + ": accountId",
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleMethodNotSupported() {

        HttpRequestMethodNotSupportedException exception =
                new HttpRequestMethodNotSupportedException("DELETE");

        var response =
                handler.handleMethodNotSupported(exception);

        assertEquals(
                HttpStatus.METHOD_NOT_ALLOWED,
                response.getStatusCode());

        assertEquals(
                405,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.METHOD_NOT_SUPPORTED_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleNoHandlerFound() {

        NoHandlerFoundException exception =
                new NoHandlerFoundException(
                        "GET",
                        "/invalid-endpoint",
                        null);

        var response =
                handler.handleNoHandlerFound(exception);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode());

        assertEquals(
                404,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.ENDPOINT_NOT_FOUND_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleDataIntegrityViolation() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Duplicate account number");

        var response =
                handler.handleDataIntegrityViolation(exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode());

        assertEquals(
                409,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.ACCOUNT_NUMBER_ALREADY_EXISTS_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleDataAccessException() {

        DataAccessException exception =
                new DataAccessException("Database error") {
                };

        var response =
                handler.handleDataAccessException(exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(
                500,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.DATABASE_ERROR_MESSAGE,
                response.getBody().getMessage());
    }


    @Test
    void shouldHandleGenericException() {

        Exception exception =
                new Exception("Unexpected error");

        var response =
                handler.handleGenericException(exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(
                500,
                response.getBody().getStatus());

        assertEquals(
                AccountConstants.INTERNAL_SERVER_ERROR_MESSAGE,
                response.getBody().getMessage());
    }
}