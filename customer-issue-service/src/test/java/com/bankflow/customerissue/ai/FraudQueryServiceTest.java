
package com.bankflow.customerissue.ai;

import com.bankflow.customerissue.client.FraudServiceClient;
import com.bankflow.customerissue.dto.FraudEvaluationResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FraudQueryServiceTest {

    private FraudServiceClient fraudServiceClient;
    private FraudQueryService fraudQueryService;

    @BeforeEach
    void setUp() {
        fraudServiceClient = mock(FraudServiceClient.class);
        fraudQueryService = new FraudQueryService(fraudServiceClient);
    }

    @Test
    void isFraudQuery_shouldReturnTrueForFraudKeyword() {
        assertTrue(fraudQueryService.isFraudQuery("I suspect fraud"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForSuspiciousTransaction() {
        assertTrue(fraudQueryService.isFraudQuery(
                "There is a suspicious transaction"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForRiskScore() {
        assertTrue(fraudQueryService.isFraudQuery("Show my risk score"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForFraudScore() {
        assertTrue(fraudQueryService.isFraudQuery("What is my fraud score?"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForBlockedTransaction() {
        assertTrue(fraudQueryService.isFraudQuery("My blocked transaction"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForFraudDetection() {
        assertTrue(fraudQueryService.isFraudQuery("Explain fraud detection"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForFlaggedTransaction() {
        assertTrue(fraudQueryService.isFraudQuery(
                "My transaction was flagged as suspicious"));
    }

    @Test
    void isFraudQuery_shouldReturnTrueForUnrecognizedTransaction() {
        assertTrue(fraudQueryService.isFraudQuery(
                "I see an unrecognized transaction"));
    }

    @Test
    void isFraudQuery_shouldBeCaseInsensitive() {
        assertTrue(fraudQueryService.isFraudQuery("FRAUD ALERT"));
    }

    @Test
    void isFraudQuery_shouldReturnFalseForGeneralMessage() {
        assertFalse(fraudQueryService.isFraudQuery(
                "How can I check my account balance?"));
    }

    @Test
    void isFraudQuery_shouldReturnFalseForNullMessage() {
        assertFalse(fraudQueryService.isFraudQuery(null));
    }

    @Test
    void isFraudQuery_shouldReturnFalseForBlankMessage() {
        assertFalse(fraudQueryService.isFraudQuery("   "));
    }

    @Test
    void getEvaluation_shouldReturnEvaluationWhenFound() {
        UUID transactionId = UUID.randomUUID();
        FraudEvaluationResponse response = new FraudEvaluationResponse();

        when(fraudServiceClient.getEvaluationByTransactionId(transactionId))
                .thenReturn(Optional.of(response));

        Optional<FraudEvaluationResponse> result =
                fraudQueryService.getEvaluation(transactionId);

        assertTrue(result.isPresent());
        assertSame(response, result.get());

        verify(fraudServiceClient)
                .getEvaluationByTransactionId(transactionId);
    }

    @Test
    void getEvaluation_shouldReturnEmptyWhenNotFound() {
        UUID transactionId = UUID.randomUUID();

        when(fraudServiceClient.getEvaluationByTransactionId(transactionId))
                .thenReturn(Optional.empty());

        Optional<FraudEvaluationResponse> result =
                fraudQueryService.getEvaluation(transactionId);

        assertTrue(result.isEmpty());
    }

    @Test
    void getEvaluation_shouldThrowExceptionWhenTransactionIdIsNull() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> fraudQueryService.getEvaluation(null));

        assertEquals("Transaction ID cannot be null",
                exception.getMessage());

        verifyNoInteractions(fraudServiceClient);
    }
}
