package com.bankflow.account.controller;

import com.bankflow.account.dto.AccountAmountRequest;
import com.bankflow.account.dto.AccountRequest;
import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.dto.AccountStatusRequest;
import com.bankflow.account.dto.OpenAccountRequest;
import com.bankflow.account.enums.AccountStatus;
import com.bankflow.account.enums.AccountType;
import com.bankflow.account.service.AccountService;
import com.bankflow.account.service.CustomerAuthorizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountControllerTest {

    @Mock
    private AccountService accountService;
    
    @Mock
    private CustomerAuthorizationService customerAuthorizationService;

    @InjectMocks
    private AccountController accountController;

    private UUID accountId;
    private UUID customerId;
    private UUID operationId;

    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {

        accountId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        operationId = UUID.randomUUID();

        accountResponse = new AccountResponse();

        accountResponse.setAccountId(accountId);
        accountResponse.setCustomerId(customerId);
        accountResponse.setAccountNumber("ACC100001");
        accountResponse.setAccountType(AccountType.SAVINGS);
        accountResponse.setCurrency("INR");
        accountResponse.setBalance(
                new BigDecimal("10000.00"));
        accountResponse.setStatus(AccountStatus.ACTIVE);
    }

    // ---------------------------------------------------------
    // CREATE ACCOUNT
    // ---------------------------------------------------------

    @Test
    void shouldCreateAccountSuccessfully() {

        OpenAccountRequest request =
                new OpenAccountRequest();
        request.setAccountType(AccountType.SAVINGS);

        when(accountService.openAccount(request))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.openAccount(request);

        assertNotNull(response);

        assertEquals(
                HttpStatus.CREATED,
                response.getStatusCode()
        );

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .openAccount(request);
    }

    // ---------------------------------------------------------
    // GET ACCOUNT BY ID
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountByIdSuccessfully() {

        when(accountService.getAccountById(accountId))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.getAccountById(accountId);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .getAccountById(accountId);
    }

    // ---------------------------------------------------------
    // GET ACCOUNTS BY CUSTOMER
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountsByCustomerIdSuccessfully() {

        List<AccountResponse> accounts =
                List.of(accountResponse);

        when(accountService.getAccountsByCustomerId(
                customerId))
                .thenReturn(accounts);

        ResponseEntity<List<AccountResponse>> response =
                accountController.getAccountsByCustomerId(
                        customerId);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accounts,
                response.getBody());

        verify(accountService)
                .getAccountsByCustomerId(customerId);
    }

    // ---------------------------------------------------------
    // GET BALANCE
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountBalanceSuccessfully() {

        when(accountService.getAccountBalance(accountId))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.getAccountBalance(accountId);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .getAccountBalance(accountId);
    }

    // ---------------------------------------------------------
    // UPDATE STATUS
    // ---------------------------------------------------------

    @Test
    void shouldUpdateAccountStatusSuccessfully() {

        AccountStatusRequest request =
                new AccountStatusRequest();

        request.setStatus(AccountStatus.BLOCKED);

        when(accountService.updateAccountStatus(
                accountId,
                AccountStatus.BLOCKED))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.updateAccountStatus(
                        accountId,
                        request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .updateAccountStatus(
                        accountId,
                        AccountStatus.BLOCKED);
    }

    // ---------------------------------------------------------
    // DEBIT
    // ---------------------------------------------------------

    @Test
    void shouldDebitAccountSuccessfully() {

        AccountAmountRequest request =
                new AccountAmountRequest();

        request.setAmount(
                new BigDecimal("1000.00"));

        request.setOperationId(operationId);

        when(accountService.debitAccount(
                accountId,
                request.getAmount(),
                operationId))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.debitAccount(
                        accountId,
                        request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .debitAccount(
                        accountId,
                        request.getAmount(),
                        operationId);
    }

    // ---------------------------------------------------------
    // CREDIT
    // ---------------------------------------------------------

    @Test
    void shouldCreditAccountSuccessfully() {

        AccountAmountRequest request =
                new AccountAmountRequest();

        request.setAmount(
                new BigDecimal("1000.00"));

        request.setOperationId(operationId);

        when(accountService.creditAccount(
                accountId,
                request.getAmount(),
                operationId))
                .thenReturn(accountResponse);

        ResponseEntity<AccountResponse> response =
                accountController.creditAccount(
                        accountId,
                        request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode());

        assertEquals(
                accountResponse,
                response.getBody());

        verify(accountService)
                .creditAccount(
                        accountId,
                        request.getAmount(),
                        operationId);
    }
}