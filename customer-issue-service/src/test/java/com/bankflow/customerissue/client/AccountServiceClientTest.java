
package com.bankflow.customerissue.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;
import com.bankflow.customerissue.exception.DownstreamServiceException;

class AccountServiceClientTest {

    private RestClient accountRestClient;

    private RestClient.RequestHeadersUriSpec<?> requestSpec;

    private RestClient.ResponseSpec responseSpec;

    private AccountServiceClient accountServiceClient;

    private String token;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {

        accountRestClient = mock(RestClient.class);

        requestSpec =
                mock(RestClient.RequestHeadersUriSpec.class);

        responseSpec =
                mock(RestClient.ResponseSpec.class);

        token = "customer-test-token";

        Jwt jwt = Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .claim("customerId", UUID.randomUUID().toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        doReturn(requestSpec)
                .when(accountRestClient)
                .get();

        doReturn(requestSpec)
                .when(requestSpec)
                .uri(
                        anyString(),
                        org.mockito.ArgumentMatchers.<Object[]>any());

        doReturn(requestSpec)
                .when(requestSpec)
                .header(anyString(), any(String[].class));

        doReturn(requestSpec)
                .when(requestSpec)
                .accept(any());

        doReturn(responseSpec)
                .when(requestSpec)
                .retrieve();

        accountServiceClient =
                new AccountServiceClient(accountRestClient);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAccountsByCustomerId_shouldReturnAccounts_whenSuccessful() {

        UUID customerId = UUID.randomUUID();

        UUID accountId = UUID.randomUUID();

        AccountLookupResponse account =
                new AccountLookupResponse();

        account.setAccountId(accountId);
        account.setCustomerId(customerId);
        account.setStatus("ACTIVE");

        List<AccountLookupResponse> expected =
                List.of(account);

        when(responseSpec.body(
                any(ParameterizedTypeReference.class)))
                .thenReturn(expected);

        List<AccountLookupResponse> actual =
                accountServiceClient.getAccountsByCustomerId(
                        customerId);

        assertNotNull(actual);

        assertEquals(1, actual.size());

        assertEquals(
                accountId,
                actual.get(0).getAccountId());

        assertEquals(
                customerId,
                actual.get(0).getCustomerId());

        assertEquals(
                "ACTIVE",
                actual.get(0).getStatus());

        verify(accountRestClient).get();

        verify(requestSpec)
                .header(
                        org.mockito.ArgumentMatchers.eq("Authorization"),
                        org.mockito.ArgumentMatchers.eq(
                                "Bearer " + token));
    }

    @Test
    void getAccountsByCustomerId_shouldThrowException_whenCustomerIdIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> accountServiceClient
                        .getAccountsByCustomerId(null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAccountsByCustomerId_shouldThrowException_whenResponseIsNull() {

        UUID customerId = UUID.randomUUID();

        when(responseSpec.body(
                any(ParameterizedTypeReference.class)))
                .thenReturn(null);

        assertThrows(
                DownstreamServiceException.class,
                () -> accountServiceClient
                        .getAccountsByCustomerId(customerId));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAccountsByCustomerId_shouldThrowException_whenHttpErrorOccurs() {

        UUID customerId = UUID.randomUUID();

        RestClientResponseException httpException =
                new RestClientResponseException(
                        "Internal Server Error",
                        500,
                        "Internal Server Error",
                        null,
                        null,
                        null);

        when(responseSpec.body(
                any(ParameterizedTypeReference.class)))
                .thenThrow(httpException);

        assertThrows(
                DownstreamServiceException.class,
                () -> accountServiceClient
                        .getAccountsByCustomerId(customerId));
    }

    @Test
    void getAccountsByCustomerId_shouldThrowException_whenServiceIsUnavailable() {

        UUID customerId = UUID.randomUUID();

        doThrow(
                new ResourceAccessException("Connection refused"))
                .when(accountRestClient)
                .get();

        assertThrows(
                DownstreamServiceException.class,
                () -> accountServiceClient
                        .getAccountsByCustomerId(customerId));
    }

    @Test
    void getAccountsByCustomerId_shouldRejectRequest_whenJwtIsMissing() {

        SecurityContextHolder.clearContext();

        UUID customerId = UUID.randomUUID();

        assertThrows(
                IllegalStateException.class,
                () -> accountServiceClient
                        .getAccountsByCustomerId(customerId));

        verifyNoInteractions(responseSpec);
    }
}
