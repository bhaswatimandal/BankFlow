package com.bankflow.customerissue.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String VALIDATION_FAILED_MESSAGE =
            "Request validation failed";

    private static final String INVALID_REQUEST_MESSAGE =
            "Request body is invalid or contains unsupported values";

    private static final String ACCESS_DENIED_MESSAGE =
            "You are not authorized to access this resource";

    private static final String AI_UNAVAILABLE_MESSAGE =
            "The AI assistant is temporarily unavailable. Please try again later.";

    private static final String INTERNAL_ERROR_MESSAGE =
            "An unexpected error occurred. Please try again later.";
    
    private static final String DOWNSTREAM_UNAVAILABLE_MESSAGE =
            "A dependent service is temporarily unavailable. Please try again later.";

    /*
     * 404 - Customer issue not found
     */
    @ExceptionHandler(CustomerIssueNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCustomerIssueNotFound(
            CustomerIssueNotFoundException exception) {

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                exception.getMessage());
    }

    /*
     * 400 - Bean validation failures
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException exception) {

        Map<String, String> validationErrors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        validationErrors.put(
                                error.getField(),
                                error.getDefaultMessage()));

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                VALIDATION_FAILED_MESSAGE,
                Map.of("validationErrors", validationErrors));
    }

    /*
     * 400 - Invalid business input
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException exception) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                exception.getMessage());
    }

    /*
     * 503 - AI service unavailable
     */
    @ExceptionHandler(AIServiceException.class)
    public ResponseEntity<Map<String, Object>> handleAIServiceException(
            AIServiceException exception) {

        logger.error(
                "AI Customer Assistant is temporarily unavailable",
                exception);

        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                AI_UNAVAILABLE_MESSAGE);
    }

    /*
     * 403 - Authenticated user does not have permission
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(
            AccessDeniedException exception) {

        return buildErrorResponse(
                HttpStatus.FORBIDDEN,
                ACCESS_DENIED_MESSAGE);
    }

    /*
     * 400 - Invalid request parameter type
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid value provided for parameter: "
                        + exception.getName());
    }

    /*
     * 400 - Missing required request parameter
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParameter(
            MissingServletRequestParameterException exception) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Required parameter is missing: "
                        + exception.getParameterName());
    }

    /*
     * 400 - Invalid JSON or unreadable request body
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableRequest(
            HttpMessageNotReadableException exception) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                INVALID_REQUEST_MESSAGE);
    }

    /*
     * 405 - Unsupported HTTP method
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception) {

        return buildErrorResponse(
                HttpStatus.METHOD_NOT_ALLOWED,
                "The requested HTTP method is not supported for this endpoint");
    }

    /*
     * 409 - Database integrity conflict
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        logger.warn(
                "Database integrity constraint violation occurred");

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "The request conflicts with existing data");
    }

    /*
     * 500 - Unexpected application error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpectedException(
            Exception exception) {

        logger.error(
                "Unexpected error occurred while processing request",
                exception);

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                INTERNAL_ERROR_MESSAGE);
    }

    /*
     * Common response builder
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status,
            String message) {

        return buildErrorResponse(
                status,
                message,
                Map.of());
    }

    /*
     * Common response builder with additional error details
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status,
            String message,
            Map<String, Object> additionalDetails) {

        Map<String, Object> errorResponse = new HashMap<>();

        errorResponse.put("timestamp", LocalDateTime.now());
        errorResponse.put("status", status.value());
        errorResponse.put("error", status.getReasonPhrase());
        errorResponse.put("message", message);

        String correlationId = MDC.get("correlationId");

        if (correlationId != null && !correlationId.isBlank()) {
            errorResponse.put("correlationId", correlationId);
        }

        errorResponse.putAll(additionalDetails);

        return ResponseEntity
                .status(status)
                .body(errorResponse);
    }
    
    /*
     * 503 - Downstream service unavailable
     */
    @ExceptionHandler(DownstreamServiceException.class)
    public ResponseEntity<Map<String, Object>> handleDownstreamServiceException(
            DownstreamServiceException exception) {

        logger.error(
                "A downstream service is temporarily unavailable",
                exception);

        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                DOWNSTREAM_UNAVAILABLE_MESSAGE);
    }
}