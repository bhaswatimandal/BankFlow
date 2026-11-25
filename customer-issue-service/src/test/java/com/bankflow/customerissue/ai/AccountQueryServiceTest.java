
package com.bankflow.customerissue.ai;

import com.bankflow.customerissue.client.AccountServiceClient;
import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;
import com.bankflow.customerissue.exception.AIServiceException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountQueryServiceTest {

    private AccountServiceClient accountServiceClient;

    private AccountQueryService accountQueryService;

    private UUID customerId;

    @BeforeEach
    void setUp() {

        accountServiceClient = mock(AccountServiceClient.class);

        accountQueryService =
                new AccountQueryService(accountServiceClient);

        customerId = UUID.randomUUID();
    }

    // ---------------------------------------------------------
    // BALANCE QUERY DETECTION
    // ---------------------------------------------------------

    @Test
    void isBalanceQuery_shouldReturnTrueForBalanceKeyword() {

        assertTrue(
                accountQueryService.isBalanceQuery(
                        "What is my account balance?"));
    }

    @Test
    void isBalanceQuery_shouldReturnTrueForHowMuchMoneyKeyword() {

        assertTrue(
                accountQueryService.isBalanceQuery(
                        "How much money do I have?"));
    }

    @Test
    void isBalanceQuery_shouldReturnTrueForAvailableFundsKeyword() {

        assertTrue(
                accountQueryService.isBalanceQuery(
                        "Show my available funds"));
    }

    @Test
    void isBalanceQuery_shouldReturnTrueForAccountFundsKeyword() {

        assertTrue(
                accountQueryService.isBalanceQuery(
                        "Tell me about my account funds"));
    }

    @Test
    void isBalanceQuery_shouldBeCaseInsensitive() {

        assertTrue(
                accountQueryService.isBalanceQuery(
                        "WHAT IS MY BALANCE?"));
    }

    @Test
    void isBalanceQuery_shouldReturnFalseForUnrelatedMessage() {

        assertFalse(
                accountQueryService.isBalanceQuery(
                        "How can I check my transaction status?"));
    }

    @Test
    void isBalanceQuery_shouldReturnFalseWhenMessageIsNull() {

        assertFalse(accountQueryService.isBalanceQuery(null));
    }

    @Test
    void isBalanceQuery_shouldReturnFalseWhenMessageIsBlank() {

        assertFalse(accountQueryService.isBalanceQuery("   "));
    }

    // ---------------------------------------------------------
    // AUTHORIZED ACCOUNT RETRIEVAL
    // ---------------------------------------------------------

    @Test
    void getAuthorizedAccounts_shouldReturnAccountsOwnedByCustomer() {

        AccountLookupResponse account1 =
                createAccount(customerId, UUID.randomUUID());

        AccountLookupResponse account2 =
                createAccount(customerId, UUID.randomUUID());

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of(account1, account2));

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertEquals(2, result.size());
        assertTrue(result.contains(account1));
        assertTrue(result.contains(account2));

        verify(accountServiceClient)
                .getAccountsByCustomerId(customerId);
    }

    @Test
    void getAuthorizedAccounts_shouldExcludeAccountsBelongingToAnotherCustomer() {

        UUID anotherCustomerId = UUID.randomUUID();

        AccountLookupResponse ownAccount =
                createAccount(customerId, UUID.randomUUID());

        AccountLookupResponse anotherCustomerAccount =
                createAccount(anotherCustomerId, UUID.randomUUID());

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(
                        List.of(ownAccount, anotherCustomerAccount));

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertEquals(1, result.size());
        assertSame(ownAccount, result.get(0));
    }

    @Test
    void getAuthorizedAccounts_shouldExcludeAccountsWithNullAccountId() {

        AccountLookupResponse validAccount =
                createAccount(customerId, UUID.randomUUID());

        AccountLookupResponse invalidAccount =
                createAccount(customerId, null);

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(
                        List.of(validAccount, invalidAccount));

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertEquals(1, result.size());
        assertSame(validAccount, result.get(0));
    }

    @Test
    void getAuthorizedAccounts_shouldExcludeNullAccountRecords() {

        AccountLookupResponse validAccount =
                createAccount(customerId, UUID.randomUUID());

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(
                        Arrays.asList(validAccount, null));

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertEquals(1, result.size());
        assertSame(validAccount, result.get(0));
    }

    // ---------------------------------------------------------
    // EMPTY ACCOUNT RESPONSE
    // ---------------------------------------------------------

    @Test
    void getAuthorizedAccounts_shouldReturnEmptyListWhenNoAccountsExist() {

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(List.of());

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getAuthorizedAccounts_shouldReturnEmptyListWhenClientReturnsNull() {

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenReturn(null);

        List<AccountLookupResponse> result =
                accountQueryService.getAuthorizedAccounts(customerId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ---------------------------------------------------------
    // CUSTOMER VALIDATION
    // ---------------------------------------------------------

    @Test
    void getAuthorizedAccounts_shouldThrowExceptionWhenCustomerIdIsNull() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> accountQueryService.getAuthorizedAccounts(null));

        assertEquals(
                "Authenticated customer ID is required",
                exception.getMessage());

        verifyNoInteractions(accountServiceClient);
    }

    // ---------------------------------------------------------
    // ACCOUNT SERVICE FAILURE
    // ---------------------------------------------------------


    // ---------------------------------------------------------
    // HELPER
    // ---------------------------------------------------------

    private AccountLookupResponse createAccount(
            UUID accountCustomerId,
            UUID accountId) {

        AccountLookupResponse account =
                new AccountLookupResponse();

        account.setCustomerId(accountCustomerId);
        account.setAccountId(accountId);

        return account;
    }
    
    @Test
    void getAuthorizedAccounts_shouldPropagateExceptionWhenClientFails() {

        when(accountServiceClient.getAccountsByCustomerId(customerId))
                .thenThrow(new RuntimeException("Account Service unavailable"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> accountQueryService.getAuthorizedAccounts(customerId)
        );

        assertEquals("Account Service unavailable", exception.getMessage());
    }
}
