
package com.bankflow.customerissue.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.bankflow.customerissue.dto.FraudEvaluationResponse;
import com.bankflow.customerissue.exception.DownstreamServiceException;

class FraudServiceClientTest {

    private RestClient restClient;
    private RestClient.RequestHeadersUriSpec<?> requestSpec;
    private RestClient.ResponseSpec responseSpec;
    private FraudServiceClient client;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {

        restClient = mock(RestClient.class);
        requestSpec = mock(RestClient.RequestHeadersUriSpec.class);
        responseSpec = mock(RestClient.ResponseSpec.class);

        doReturn(requestSpec).when(restClient).get();

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(anyString(), Mockito.<Object[]>any());

        doReturn(responseSpec).when(requestSpec).retrieve();

        client = new FraudServiceClient(restClient);
    }

    private FraudEvaluationResponse createFraudResponse(UUID transactionId) {

        FraudEvaluationResponse response =
                new FraudEvaluationResponse();

        response.setTransactionId(transactionId);
        response.setDecision("APPROVED");
        response.setRiskScore(20);
        response.setTriggeredRules(List.of("LOW_RISK"));
        response.setEvaluatedAt(
                Instant.parse("2026-10-29T10:00:00Z")
        );

        return response;
    }

    private RestClientResponseException httpException(int status) {

        return new RestClientResponseException(
                "HTTP error",
                status,
                "HTTP error",
                null,
                null,
                null
        );
    }

    @Test
    void getEvaluationByTransactionId_shouldReturnEvaluation_whenSuccessful() {

        UUID transactionId = UUID.randomUUID();

        FraudEvaluationResponse expected =
                createFraudResponse(transactionId);

        when(responseSpec.body(FraudEvaluationResponse.class))
                .thenReturn(expected);

        Optional<FraudEvaluationResponse> actual =
                client.getEvaluationByTransactionId(transactionId);

        assertTrue(actual.isPresent());
        assertEquals(transactionId, actual.get().getTransactionId());
        assertEquals("APPROVED", actual.get().getDecision());
        assertEquals(20, actual.get().getRiskScore());
        assertEquals(List.of("LOW_RISK"), actual.get().getTriggeredRules());

        verify(restClient).get();
        verify(requestSpec).retrieve();
    }

    @Test
    void getEvaluationByTransactionId_shouldReturnEmpty_whenResponseIsNull() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(FraudEvaluationResponse.class))
                .thenReturn(null);

        Optional<FraudEvaluationResponse> actual =
                client.getEvaluationByTransactionId(transactionId);

        assertNotNull(actual);
        assertTrue(actual.isEmpty());
    }

    @Test
    void getEvaluationByTransactionId_shouldThrowException_whenIdIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getEvaluationByTransactionId(null)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void getEvaluationByTransactionId_shouldReturnEmpty_whenHttp404() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(FraudEvaluationResponse.class))
                .thenThrow(httpException(404));

        Optional<FraudEvaluationResponse> actual =
                client.getEvaluationByTransactionId(transactionId);

        assertTrue(actual.isEmpty());
    }

    @Test
    void getEvaluationByTransactionId_shouldWrapException_whenHttp500() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(FraudEvaluationResponse.class))
                .thenThrow(httpException(500));

        DownstreamServiceException exception = assertThrows(
                DownstreamServiceException.class,
                () -> client.getEvaluationByTransactionId(transactionId)
        );

        assertEquals(
                "Fraud Service returned an error",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());
    }

    @Test
    void getEvaluationByTransactionId_shouldWrapException_whenServiceUnavailable() {

        UUID transactionId = UUID.randomUUID();

        when(restClient.get())
                .thenThrow(new ResourceAccessException("Connection refused"));

        DownstreamServiceException exception = assertThrows(
                DownstreamServiceException.class,
                () -> client.getEvaluationByTransactionId(transactionId)
        );

        assertEquals(
                "Fraud Service is temporarily unavailable",
                exception.getMessage()
        );
    }

    @Test
    void getEvaluationByTransactionId_shouldWrapException_whenRestClientFails() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(FraudEvaluationResponse.class))
                .thenThrow(new RestClientException("Unexpected client error"));

        DownstreamServiceException exception = assertThrows(
                DownstreamServiceException.class,
                () -> client.getEvaluationByTransactionId(transactionId)
        );

        assertEquals(
                "Unable to retrieve fraud evaluation",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());
    }
}
