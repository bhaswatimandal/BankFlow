package com.bankflow.transaction.dto;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorResponseTest {

    @Test
    void testTwoArgumentConstructor() {

        ErrorResponse response =
                new ErrorResponse(
                        400,
                        "Bad request");

        assertEquals(400, response.getStatus());
        assertEquals("Bad request", response.getMessage());
    }

    @Test
    void testThreeArgumentConstructor() {

        Map<String, String> errors =
                Map.of(
                        "amount",
                        "Amount must be greater than zero");

        ErrorResponse response =
                new ErrorResponse(
                        400,
                        "Validation failed",
                        errors);

        assertEquals(400, response.getStatus());
        assertEquals(
                "Validation failed",
                response.getMessage());

        assertEquals(
                errors,
                response.getErrors());
    }
}