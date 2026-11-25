package com.bankflow.transaction.client;

import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FraudServiceClientTest {

    @Mock
    private FraudClient fraudClient;

    @InjectMocks
    private FraudServiceClient fraudServiceClient;

    @Test
    void shouldEvaluateTransactionSuccessfully() {

        UUID transactionId = UUID.randomUUID();

        FraudEvaluationRequest request =
                createRequest(transactionId);

        FraudEvaluationResponse response =
                new FraudEvaluationResponse();

        response.setTransactionId(transactionId);
        response.setDecision("APPROVE");
        response.setRiskScore(10);

        when(fraudClient.evaluate(request))
                .thenReturn(response);

        FraudEvaluationResponse result =
                fraudServiceClient.evaluateTransaction(request);

        assertNotNull(result);
        assertEquals(transactionId, result.getTransactionId());
        assertEquals("APPROVE", result.getDecision());
        assertEquals(10, result.getRiskScore());

        verify(fraudClient).evaluate(request);
    }

    @Test
    void shouldReturnReviewDecisionFromFraudService() {

        UUID transactionId = UUID.randomUUID();

        FraudEvaluationRequest request =
                createRequest(transactionId);

        FraudEvaluationResponse response =
                new FraudEvaluationResponse();

        response.setTransactionId(transactionId);
        response.setDecision("REVIEW");
        response.setRiskScore(50);

        when(fraudClient.evaluate(request))
                .thenReturn(response);

        FraudEvaluationResponse result =
                fraudServiceClient.evaluateTransaction(request);

        assertEquals("REVIEW", result.getDecision());
        assertEquals(50, result.getRiskScore());

        verify(fraudClient).evaluate(request);
    }

    @Test
    void shouldPropagateFraudServiceException() {

        FraudEvaluationRequest request =
                createRequest(UUID.randomUUID());

        when(fraudClient.evaluate(request))
                .thenThrow(new RuntimeException(
                        "Fraud Service unavailable"));

        RuntimeException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        RuntimeException.class,
                        () -> fraudServiceClient
                                .evaluateTransaction(request));

        assertEquals(
                "Fraud Service unavailable",
                exception.getMessage());

        verify(fraudClient).evaluate(request);
    }

    private FraudEvaluationRequest createRequest(UUID transactionId) {

        FraudEvaluationRequest request =
                new FraudEvaluationRequest();

        request.setTransactionId(transactionId);
        request.setSourceAccountId(UUID.randomUUID());
        request.setDestinationAccountId(UUID.randomUUID());
        request.setCustomerId(UUID.randomUUID());
        request.setAmount(new BigDecimal("1000.00"));
        request.setCurrency("INR");
        request.setTransactionType("TRANSFER");

        return request;
    }
}