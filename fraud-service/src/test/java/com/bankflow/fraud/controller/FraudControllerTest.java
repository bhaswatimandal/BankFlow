
package com.bankflow.fraud.controller;

import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.dto.FraudEvaluationResponse;
import com.bankflow.fraud.service.FraudEvaluationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FraudControllerTest {

    private FraudEvaluationService fraudEvaluationService;
    private FraudController fraudController;

    @BeforeEach
    void setUp() {
        fraudEvaluationService = mock(FraudEvaluationService.class);
        fraudController = new FraudController(fraudEvaluationService);
    }

    @Test
    void shouldReturnSuccessfulResponseWhenFraudEvaluationSucceeds() {
        FraudEvaluationRequest request = new FraudEvaluationRequest();
        FraudEvaluationResponse expectedResponse =
                new FraudEvaluationResponse();

        when(fraudEvaluationService.evaluate(request))
                .thenReturn(expectedResponse);

        ResponseEntity<FraudEvaluationResponse> response =
                fraudController.evaluateTransaction(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expectedResponse, response.getBody());

        verify(fraudEvaluationService).evaluate(request);
    }

    @Test
    void shouldReturnExistingEvaluationByTransactionId() {
        UUID transactionId = UUID.randomUUID();
        FraudEvaluationResponse expectedResponse =
                new FraudEvaluationResponse();

        when(fraudEvaluationService.getEvaluationByTransactionId(transactionId))
                .thenReturn(Optional.of(expectedResponse));

        ResponseEntity<FraudEvaluationResponse> response =
                fraudController.getEvaluationByTransactionId(transactionId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expectedResponse, response.getBody());

        verify(fraudEvaluationService)
                .getEvaluationByTransactionId(transactionId);
    }

    @Test
    void shouldReturnNotFoundWhenEvaluationDoesNotExist() {
        UUID transactionId = UUID.randomUUID();

        when(fraudEvaluationService.getEvaluationByTransactionId(transactionId))
                .thenReturn(Optional.empty());

        ResponseEntity<FraudEvaluationResponse> response =
                fraudController.getEvaluationByTransactionId(transactionId);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());

        verify(fraudEvaluationService)
                .getEvaluationByTransactionId(transactionId);
    }
}
