
package com.bankflow.customerissue.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.DefaultUriBuilderFactory;
import org.springframework.web.util.UriBuilder;

import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.exception.TransactionServiceException;

class TransactionServiceClientTest {

    private RestClient restClient;
    private RestClient.RequestHeadersUriSpec<?> requestSpec;
    private RestClient.ResponseSpec responseSpec;
    private TransactionServiceClient client;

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

        client = new TransactionServiceClient(restClient);
    }

    private TransactionLookupResponse createTransaction(UUID transactionId) {

        TransactionLookupResponse response =
                new TransactionLookupResponse();

        response.setTransactionId(transactionId);
        response.setAmount(new BigDecimal("125.50"));
        response.setCurrency("INR");
        response.setType("TRANSFER");
        response.setStatus("SUCCESS");
        response.setCreatedAt(Instant.parse("2026-10-29T10:00:00Z"));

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

    // ---------------------------------------------------------
    // getTransactionById()
    // ---------------------------------------------------------

    @Test
    void getTransactionById_shouldReturnTransaction_whenSuccessful() {

        UUID transactionId = UUID.randomUUID();

        TransactionLookupResponse expected =
                createTransaction(transactionId);

        when(responseSpec.body(TransactionLookupResponse.class))
                .thenReturn(expected);

        TransactionLookupResponse actual =
                client.getTransactionById(transactionId);

        assertNotNull(actual);
        assertEquals(transactionId, actual.getTransactionId());
        assertEquals(new BigDecimal("125.50"), actual.getAmount());
        assertEquals("INR", actual.getCurrency());
        assertEquals("TRANSFER", actual.getType());
        assertEquals("SUCCESS", actual.getStatus());

        verify(restClient).get();
        verify(requestSpec).retrieve();
    }

    @Test
    void getTransactionById_shouldThrowException_whenIdIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getTransactionById(null)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void getTransactionById_shouldThrowException_whenResponseIsNull() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(TransactionLookupResponse.class))
                .thenReturn(null);

        assertThrows(
                TransactionServiceException.class,
                () -> client.getTransactionById(transactionId)
        );
    }

    @Test
    void getTransactionById_shouldWrapException_whenHttp404() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(TransactionLookupResponse.class))
                .thenThrow(httpException(404));

        TransactionServiceException exception = assertThrows(
                TransactionServiceException.class,
                () -> client.getTransactionById(transactionId)
        );

        assertEquals(
                "Transaction not found or unavailable",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());
    }

    @Test
    void getTransactionById_shouldWrapException_whenHttp500() {

        UUID transactionId = UUID.randomUUID();

        when(responseSpec.body(TransactionLookupResponse.class))
                .thenThrow(httpException(500));

        TransactionServiceException exception = assertThrows(
                TransactionServiceException.class,
                () -> client.getTransactionById(transactionId)
        );

        assertEquals(
                "Transaction Service returned an error",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());
    }

    @Test
    void getTransactionById_shouldWrapException_whenServiceUnavailable() {

        UUID transactionId = UUID.randomUUID();

        when(restClient.get())
                .thenThrow(new ResourceAccessException("Connection refused"));

        TransactionServiceException exception = assertThrows(
                TransactionServiceException.class,
                () -> client.getTransactionById(transactionId)
        );

        assertEquals(
                "Transaction Service is temporarily unavailable",
                exception.getMessage()
        );
    }

    // ---------------------------------------------------------
    // getRecentTransactions()
    // ---------------------------------------------------------

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldReturnTransactions_whenSuccessful()
            throws Exception {

        UUID accountId1 = UUID.randomUUID();
        UUID accountId2 = UUID.randomUUID();

        List<TransactionLookupResponse> expected = List.of(
                createTransaction(UUID.randomUUID()),
                createTransaction(UUID.randomUUID())
        );

        doAnswer(invocation -> {

            Function<UriBuilder, URI> uriFunction =
                    invocation.getArgument(0);

            URI uri = uriFunction.apply(
                    new DefaultUriBuilderFactory().builder()
            );

            assertTrue(uri.toString().contains("accountIds="));
            assertTrue(uri.toString().contains("limit=5"));

            return requestSpec;

        }).when(requestSpec).uri(Mockito.<Function<UriBuilder, URI>>any());

        doReturn(expected)
                .when(responseSpec)
                .body(Mockito.<ParameterizedTypeReference<List<TransactionLookupResponse>>>any());

        List<TransactionLookupResponse> actual =
                client.getRecentTransactions(
                        List.of(accountId1, accountId2),
                        5
                );

        assertNotNull(actual);
        assertEquals(2, actual.size());

        verify(restClient).get();
        verify(requestSpec).retrieve();
    }

    @Test
    void getRecentTransactions_shouldThrowException_whenAccountIdsAreNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getRecentTransactions(null, 5)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void getRecentTransactions_shouldThrowException_whenAccountIdsAreEmpty() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getRecentTransactions(List.of(), 5)
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void getRecentTransactions_shouldThrowException_whenLimitIsZero() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 0
                )
        );

        verifyNoInteractions(restClient);
    }

    @Test
    void getRecentTransactions_shouldThrowException_whenLimitExceedsMaximum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 11
                )
        );

        verifyNoInteractions(restClient);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldAcceptMinimumLimit() {

        List<TransactionLookupResponse> expected = List.of(
                createTransaction(UUID.randomUUID())
        );

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(Mockito.<Function<UriBuilder, URI>>any());

        doReturn(expected)
                .when(responseSpec)
                .body(Mockito.<ParameterizedTypeReference<List<TransactionLookupResponse>>>any());

        List<TransactionLookupResponse> actual =
                client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 1
                );

        assertEquals(1, actual.size());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldAcceptMaximumLimit() {

        List<TransactionLookupResponse> expected = List.of(
                createTransaction(UUID.randomUUID())
        );

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(Mockito.<Function<UriBuilder, URI>>any());

        doReturn(expected)
                .when(responseSpec)
                .body(Mockito.<ParameterizedTypeReference<List<TransactionLookupResponse>>>any());

        List<TransactionLookupResponse> actual =
                client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 10
                );

        assertEquals(1, actual.size());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldThrowException_whenResponseIsNull() {

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(Mockito.<Function<UriBuilder, URI>>any());

        doReturn(null)
                .when(responseSpec)
                .body(Mockito.<ParameterizedTypeReference<List<TransactionLookupResponse>>>any());

        assertThrows(
                TransactionServiceException.class,
                () -> client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 5
                )
        );
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldWrapException_whenHttpError() {

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(Mockito.<Function<UriBuilder, URI>>any());

        doThrow(httpException(500))
                .when(responseSpec)
                .body(Mockito.<ParameterizedTypeReference<List<TransactionLookupResponse>>>any());

        TransactionServiceException exception = assertThrows(
                TransactionServiceException.class,
                () -> client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 5
                )
        );

        assertEquals(
                "Unable to retrieve recent transactions",
                exception.getMessage()
        );

        assertNotNull(exception.getCause());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void getRecentTransactions_shouldWrapException_whenServiceUnavailable() {

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(Mockito.<Function<UriBuilder, URI>>any());

        doThrow(new ResourceAccessException("Connection refused"))
                .when(requestSpec)
                .retrieve();

        TransactionServiceException exception = assertThrows(
                TransactionServiceException.class,
                () -> client.getRecentTransactions(
                        List.of(UUID.randomUUID()), 5
                )
        );

        assertEquals(
                "Transaction Service is temporarily unavailable",
                exception.getMessage()
        );
    }
}
