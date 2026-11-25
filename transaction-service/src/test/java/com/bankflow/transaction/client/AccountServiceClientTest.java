package com.bankflow.transaction.client;

import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceClientTest {

    @Mock
    private AccountClient accountClient;

    @InjectMocks
    private AccountServiceClient accountServiceClient;

    @Test
    void shouldCreditAccountSuccessfully() {

        UUID accountId = UUID.randomUUID();

        AccountAmountRequest request =
                new AccountAmountRequest(
                        new BigDecimal("500.00"),
                        UUID.randomUUID());

        AccountResponse response =
                createAccountResponse(accountId);

        when(accountClient.creditAccount(accountId, request))
                .thenReturn(response);

        AccountResponse result =
                accountServiceClient.creditAccount(
                        accountId,
                        request);

        assertNotNull(result);
        assertEquals(accountId, result.getAccountId());

        verify(accountClient)
                .creditAccount(accountId, request);
    }

    @Test
    void shouldGetAccountsByCustomerIdSuccessfully() {

        UUID customerId = UUID.randomUUID();

        AccountResponse account1 =
                createAccountResponse(UUID.randomUUID());

        AccountResponse account2 =
                createAccountResponse(UUID.randomUUID());

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account1, account2));

        List<AccountResponse> result =
                accountServiceClient.getAccountsByCustomerId(customerId);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(account1, result.get(0));
        assertEquals(account2, result.get(1));

        verify(accountClient)
                .getAccountsByCustomerId(customerId);
    }

    @Test
    void shouldReturnEmptyListWhenCustomerHasNoAccounts() {

        UUID customerId = UUID.randomUUID();

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of());

        List<AccountResponse> result =
                accountServiceClient.getAccountsByCustomerId(customerId);

        assertNotNull(result);
        assertEquals(0, result.size());

        verify(accountClient)
                .getAccountsByCustomerId(customerId);
    }

    @Test
    void shouldGetAccountForTransactionSuccessfully() {

        UUID accountId = UUID.randomUUID();

        AccountResponse response =
                createAccountResponse(accountId);

        when(accountClient.getAccountForTransaction(accountId, null))
                .thenReturn(response);

        AccountResponse result =
                accountServiceClient.getAccountForTransaction(accountId);

        assertNotNull(result);
        assertEquals(accountId, result.getAccountId());

        verify(accountClient)
                .getAccountForTransaction(accountId, null);
    }

    @Test
    void shouldPropagateAccountServiceException() {

        UUID accountId = UUID.randomUUID();

        when(accountClient.getAccountForTransaction(accountId, null))
                .thenThrow(new RuntimeException(
                        "Account Service unavailable"));

        RuntimeException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        RuntimeException.class,
                        () -> accountServiceClient
                                .getAccountForTransaction(accountId));

        assertEquals(
                "Account Service unavailable",
                exception.getMessage());

        verify(accountClient)
                .getAccountForTransaction(accountId, null);
    }

    private AccountResponse createAccountResponse(UUID accountId) {

        AccountResponse response =
                new AccountResponse();

        response.setAccountId(accountId);
        response.setCustomerId(UUID.randomUUID());
        response.setCurrency("INR");
        response.setStatus("ACTIVE");

        return response;
    }
}