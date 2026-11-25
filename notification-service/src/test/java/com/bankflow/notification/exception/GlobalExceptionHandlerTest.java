
package com.bankflow.notification.exception;

import com.bankflow.notification.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    private HttpServletRequest request() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/v1/notifications");
        return request;
    }

    @Test
    void shouldHandleIllegalArgumentException() {
        ResponseEntity<ErrorResponse> response =
                handler.handleIllegalArgumentException(
                        new IllegalArgumentException("Invalid customer ID"),
                        request());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid customer ID", response.getBody().getMessage());
        assertEquals("/api/v1/notifications", response.getBody().getPath());
        assertNotNull(response.getBody().getTimestamp());
    }

    @Test
    void shouldHandleUnreadableRequest() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnreadableRequest(
                        new org.springframework.http.converter.HttpMessageNotReadableException(
                                "Invalid JSON", null),
                        request());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid request body", response.getBody().getMessage());
    }

    @Test
    void shouldHandleDataIntegrityViolation() {
        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrityViolation(
                        new DataIntegrityViolationException("Duplicate record"),
                        request());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(
                "Database constraint violation",
                response.getBody().getMessage());
    }

    @Test
    void shouldHandleDataAccessException() {
        ResponseEntity<ErrorResponse> response =
                handler.handleDataAccessException(
                        new DataAccessResourceFailureException("Database unavailable"),
                        request());

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(
                "Database operation failed",
                response.getBody().getMessage());
    }

    @Test
    void shouldHandleUnexpectedException() {
        ResponseEntity<ErrorResponse> response =
                handler.handleGenericException(
                        new RuntimeException("Internal details"),
                        request());

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode());

        assertEquals(
                "An unexpected error occurred",
                response.getBody().getMessage());

        assertFalse(
                response.getBody().getMessage().contains("Internal details"));
    }

    @Test
    void shouldHandleAccessDeniedException() {
        ResponseEntity<ErrorResponse> response =
                handler.handleAccessDeniedException(
                        new AccessDeniedException("Access denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("FORBIDDEN", response.getBody().getError());
        assertEquals("Access denied", response.getBody().getMessage());
    }
}
