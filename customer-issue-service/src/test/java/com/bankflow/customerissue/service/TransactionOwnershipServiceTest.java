
package com.bankflow.customerissue.service;

import com.bankflow.customerissue.client.AccountServiceClient;
import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;
import com.bankflow.customerissue.client.TransactionServiceClient;
import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.exception.TransactionServiceException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionOwnershipServiceTest {

    @Mock
    private TransactionServiceClient transactionClient;

    @Mock
    private AccountServiceClient accountClient;

    @InjectMocks
    private TransactionOwnershipService service;

    private UUID customerId;
    private UUID transactionId;
    private UUID customerAccountId;
    private UUID otherAccountId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        transactionId = UUID.randomUUID();
        customerAccountId = UUID.randomUUID();
        otherAccountId = UUID.randomUUID();
    }

    private AccountLookupResponse account(UUID accountId, UUID ownerId) {
        AccountLookupResponse account = new AccountLookupResponse();
        account.setAccountId(accountId);
        account.setCustomerId(ownerId);
        account.setStatus("ACTIVE");
        return account;
    }

    private TransactionLookupResponse transaction(
            UUID sourceId, UUID destinationId) {

        TransactionLookupResponse transaction =
                new TransactionLookupResponse();

        transaction.setTransactionId(transactionId);
        transaction.setSourceAccountId(sourceId);
        transaction.setDestinationAccountId(destinationId);

        return transaction;
    }

    @Test
    void getAuthorizedTransaction_whenSourceAccountOwned_shouldReturnTransaction() {
        TransactionLookupResponse transaction =
                transaction(customerAccountId, otherAccountId);

        when(transactionClient.getTransactionById(transactionId))
                .thenReturn(transaction);

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        assertSame(
                transaction,
                service.getAuthorizedTransaction(customerId, transactionId)
        );
    }

    @Test
    void getAuthorizedTransaction_whenDestinationAccountOwned_shouldReturnTransaction() {
        TransactionLookupResponse transaction =
                transaction(otherAccountId, customerAccountId);

        when(transactionClient.getTransactionById(transactionId))
                .thenReturn(transaction);

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        assertNotNull(
                service.getAuthorizedTransaction(customerId, transactionId)
        );
    }

    @Test
    void getAuthorizedTransaction_whenNeitherAccountOwned_shouldThrowException() {
        when(transactionClient.getTransactionById(transactionId))
                .thenReturn(transaction(otherAccountId, UUID.randomUUID()));

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        assertThrows(
                TransactionServiceException.class,
                () -> service.getAuthorizedTransaction(customerId, transactionId)
        );
    }

    @Test
    void getAuthorizedTransaction_whenCustomerIdNull_shouldRejectRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getAuthorizedTransaction(null, transactionId)
        );

        verifyNoInteractions(transactionClient, accountClient);
    }

    @Test
    void getAuthorizedTransaction_whenTransactionIdNull_shouldRejectRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getAuthorizedTransaction(customerId, null)
        );

        verifyNoInteractions(transactionClient, accountClient);
    }

    @Test
    void getAuthorizedTransaction_whenAccountListNull_shouldRejectOwnership() {
        when(transactionClient.getTransactionById(transactionId))
                .thenReturn(transaction(customerAccountId, otherAccountId));

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(null);

        assertThrows(
                TransactionServiceException.class,
                () -> service.getAuthorizedTransaction(customerId, transactionId)
        );
    }

    @Test
    void getRecentAuthorizedTransactions_shouldReturnOnlyOwnedTransactions() {
        UUID secondAccountId = UUID.randomUUID();

        TransactionLookupResponse owned =
                transaction(customerAccountId, otherAccountId);

        TransactionLookupResponse notOwned =
                transaction(UUID.randomUUID(), UUID.randomUUID());

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(
                        account(customerAccountId, customerId),
                        account(secondAccountId, customerId)
                ));

        doReturn(Arrays.asList(owned, notOwned, null))
        .when(transactionClient)
        .getRecentTransactions(anyList(), eq(5));

        List<TransactionLookupResponse> result =
                service.getRecentAuthorizedTransactions(customerId, 5);

        assertEquals(1, result.size());
        assertSame(owned, result.get(0));
    }

    @Test
    void getRecentAuthorizedTransactions_whenNoAccounts_shouldReturnEmptyList() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of());

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 5).isEmpty()
        );

        verifyNoInteractions(transactionClient);
    }

    @Test
    void getRecentAuthorizedTransactions_whenAccountResponseNull_shouldReturnEmptyList() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(null);

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 5).isEmpty()
        );

        verifyNoInteractions(transactionClient);
    }

    @Test
    void getRecentAuthorizedTransactions_shouldFilterNullAndForeignAccounts() {
        List<AccountLookupResponse> accounts = new ArrayList<>();

        accounts.add(account(customerAccountId, customerId));
        accounts.add(account(UUID.randomUUID(), UUID.randomUUID()));
        accounts.add(null);

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(accounts);

        when(transactionClient.getRecentTransactions(anyList(), eq(3)))
                .thenReturn(List.of(
                        transaction(customerAccountId, otherAccountId)));

        List<TransactionLookupResponse> result =
                service.getRecentAuthorizedTransactions(customerId, 3);

        assertEquals(1, result.size());
    }

    @Test
    void getRecentAuthorizedTransactions_whenTransactionsNull_shouldReturnEmptyList() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        when(transactionClient.getRecentTransactions(anyList(), eq(5)))
                .thenReturn(null);

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 5).isEmpty()
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenTransactionsEmpty_shouldReturnEmptyList() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        when(transactionClient.getRecentTransactions(anyList(), eq(5)))
                .thenReturn(List.of());

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 5).isEmpty()
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenCustomerIdNull_shouldRejectRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getRecentAuthorizedTransactions(null, 5)
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenLimitBelowMinimum_shouldRejectRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getRecentAuthorizedTransactions(customerId, 0)
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenLimitAboveMaximum_shouldRejectRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getRecentAuthorizedTransactions(customerId, 11)
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenLimitAtMinimum_shouldAcceptRequest() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        when(transactionClient.getRecentTransactions(anyList(), eq(1)))
                .thenReturn(List.of());

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 1).isEmpty()
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenLimitAtMaximum_shouldAcceptRequest() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        when(transactionClient.getRecentTransactions(anyList(), eq(10)))
                .thenReturn(List.of());

        assertTrue(
                service.getRecentAuthorizedTransactions(customerId, 10).isEmpty()
        );
    }

    @Test
    void getAuthorizedTransaction_whenAccountServiceFails_shouldPropagateException() {
        when(transactionClient.getTransactionById(transactionId))
                .thenReturn(transaction(customerAccountId, otherAccountId));

        when(accountClient.getAccountsByCustomerId(customerId))
                .thenThrow(new RuntimeException("Account Service unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> service.getAuthorizedTransaction(customerId, transactionId)
        );
    }

    @Test
    void getRecentAuthorizedTransactions_whenTransactionServiceFails_shouldPropagateException() {
        when(accountClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account(customerAccountId, customerId)));

        when(transactionClient.getRecentTransactions(anyList(), eq(5)))
                .thenThrow(new RuntimeException("Transaction Service unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> service.getRecentAuthorizedTransactions(customerId, 5)
        );
    }
}
