package com.bankflow.account.service;

import com.bankflow.account.dto.AccountRequest;
import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.entity.Account;
import com.bankflow.account.entity.AccountOperation;
import com.bankflow.account.enums.AccountStatus;
import com.bankflow.account.enums.AccountType;
import com.bankflow.account.exception.AccountNotFoundException;
import com.bankflow.account.repository.AccountOperationRepository;
import com.bankflow.account.repository.AccountRepository;
import com.bankflow.account.utils.AccountMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private AccountOperationRepository accountOperationRepository;
    
    @Mock
    private CustomerAuthorizationService customerAuthorizationService;

    @InjectMocks
    private AccountServiceImpl accountService;

    private UUID accountId;
    private UUID customerId;
    private UUID operationId;

    private Account account;
    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {

        accountId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        operationId = UUID.randomUUID();

        account = new Account();

        account.setCustomerId(customerId);
        account.setAccountNumber("ACC100001");
        account.setAccountType(AccountType.SAVINGS);
        account.setCurrency("INR");
        account.setBalance(new BigDecimal("10000.00"));
        account.setStatus(AccountStatus.ACTIVE);

        accountResponse = new AccountResponse();

        accountResponse.setAccountId(accountId);
        accountResponse.setCustomerId(customerId);
        accountResponse.setAccountNumber("ACC100001");
        accountResponse.setAccountType(AccountType.SAVINGS);
        accountResponse.setCurrency("INR");
        accountResponse.setBalance(new BigDecimal("10000.00"));
        accountResponse.setStatus(AccountStatus.ACTIVE);
        
       
    }

    // ---------------------------------------------------------
    // CREATE ACCOUNT
    // ---------------------------------------------------------

    @Test
    void shouldCreateAccountSuccessfully() {

        AccountRequest request = new AccountRequest();

        request.setCustomerId(customerId);
        request.setAccountNumber("ACC100001");
        request.setAccountType(AccountType.SAVINGS);
        request.setCurrency("INR");
        request.setBalance(new BigDecimal("10000.00"));

        when(accountRepository.existsByAccountNumber(
                request.getAccountNumber()))
                .thenReturn(false);

        when(accountMapper.toEntity(request))
                .thenReturn(account);

        when(accountRepository.save(account))
                .thenReturn(account);

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);
        
        when(customerAuthorizationService.getAuthenticatedCustomerId())
        .thenReturn(customerId);

        AccountResponse result =
                accountService.createAccount(request);

        assertNotNull(result);

        assertEquals(
                AccountStatus.ACTIVE,
                account.getStatus());

        assertEquals(
                accountResponse,
                result);

        verify(accountRepository)
                .existsByAccountNumber("ACC100001");

        verify(accountRepository)
                .save(account);

        verify(accountMapper)
                .toResponse(account);
    }

    @Test
    void shouldThrowExceptionWhenAccountNumberAlreadyExists() {

        AccountRequest request = new AccountRequest();

        request.setCustomerId(customerId);
        request.setAccountNumber("ACC100001");
        request.setAccountType(AccountType.SAVINGS);
        request.setCurrency("INR");
        request.setBalance(new BigDecimal("10000.00"));

        when(accountRepository.existsByAccountNumber(
                request.getAccountNumber()))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.createAccount(request));

        verify(accountRepository)
                .existsByAccountNumber("ACC100001");

        verify(accountRepository, never())
                .save(any(Account.class));
    }

    // ---------------------------------------------------------
    // GET ACCOUNT BY ID
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountByIdSuccessfully() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.getAccountById(accountId);

        assertEquals(
                accountResponse,
                result);

        verify(accountRepository)
                .findById(accountId);

        verify(accountMapper)
                .toResponse(account);
    }

    @Test
    void shouldThrowExceptionWhenAccountNotFoundById() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.getAccountById(accountId));

        verify(accountRepository)
                .findById(accountId);

        verify(accountMapper, never())
                .toResponse(any(Account.class));
    }

    // ---------------------------------------------------------
    // GET ACCOUNTS BY CUSTOMER
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountsByCustomerIdSuccessfully() {

        Account secondAccount = new Account();

        secondAccount.setCustomerId(customerId);
        secondAccount.setAccountNumber("ACC100002");
        secondAccount.setAccountType(AccountType.CURRENT);
        secondAccount.setCurrency("INR");
        secondAccount.setBalance(new BigDecimal("5000.00"));
        secondAccount.setStatus(AccountStatus.ACTIVE);

        AccountResponse secondResponse =
                new AccountResponse();

        secondResponse.setAccountNumber("ACC100002");

        when(accountRepository.findByCustomerId(customerId))
                .thenReturn(List.of(account, secondAccount));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        when(accountMapper.toResponse(secondAccount))
                .thenReturn(secondResponse);

        List<AccountResponse> result =
                accountService.getAccountsByCustomerId(
                        customerId);

        assertEquals(
                2,
                result.size());

        assertEquals(
                accountResponse,
                result.get(0));

        assertEquals(
                secondResponse,
                result.get(1));

        verify(accountRepository)
                .findByCustomerId(customerId);

        verify(accountMapper)
                .toResponse(account);

        verify(accountMapper)
                .toResponse(secondAccount);
    }

    // ---------------------------------------------------------
    // GET BALANCE
    // ---------------------------------------------------------

    @Test
    void shouldGetAccountBalanceSuccessfully() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.getAccountBalance(accountId);

        assertEquals(
                accountResponse,
                result);

        verify(accountRepository)
                .findById(accountId);

        verify(accountMapper)
                .toResponse(account);
    }

    @Test
    void shouldThrowExceptionWhenBalanceAccountNotFound() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.getAccountBalance(accountId));

        verify(accountRepository)
                .findById(accountId);

        verify(accountMapper, never())
                .toResponse(any(Account.class));
    }

    // ---------------------------------------------------------
    // UPDATE STATUS
    // ---------------------------------------------------------

    @Test
    void shouldUpdateAccountStatusSuccessfully() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountRepository.saveAndFlush(account))
                .thenReturn(account);

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.updateAccountStatus(
                        accountId,
                        AccountStatus.BLOCKED);

        assertEquals(
                AccountStatus.BLOCKED,
                account.getStatus());

        assertEquals(
                accountResponse,
                result);

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository)
                .saveAndFlush(account);

        verify(accountMapper)
                .toResponse(account);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingStatusForMissingAccount() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.updateAccountStatus(
                        accountId,
                        AccountStatus.BLOCKED));

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));
    }

    // ---------------------------------------------------------
    // DEBIT
    // ---------------------------------------------------------

    @Test
    void shouldDebitAccountSuccessfully() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountRepository.saveAndFlush(account))
                .thenReturn(account);

        when(accountOperationRepository.saveAndFlush(
                any(AccountOperation.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.debitAccount(
                        accountId,
                        amount,
                        operationId);

        assertEquals(
                0,
                new BigDecimal("9000.00")
                        .compareTo(account.getBalance()));

        assertEquals(
                accountResponse,
                result);

        verify(accountOperationRepository)
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT");

        verify(accountRepository)
                .saveAndFlush(account);

        verify(accountOperationRepository)
                .saveAndFlush(any(AccountOperation.class));

        ArgumentCaptor<AccountOperation> captor =
                ArgumentCaptor.forClass(AccountOperation.class);

        verify(accountOperationRepository)
                .saveAndFlush(captor.capture());

        AccountOperation operation =
                captor.getValue();

        assertEquals(
                accountId,
                operation.getAccountId());

        assertEquals(
                operationId,
                operation.getOperationId());

        assertEquals(
                "DEBIT",
                operation.getOperationType());

        assertEquals(
                0,
                amount.compareTo(operation.getAmount()));

        assertEquals(
                "COMPLETED",
                operation.getStatus());
    }

    @Test
    void shouldReturnExistingAccountWhenDebitOperationAlreadyExists() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        AccountOperation existingOperation =
                new AccountOperation();

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT"))
                .thenReturn(Optional.of(existingOperation));

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.debitAccount(
                        accountId,
                        amount,
                        operationId);

        assertEquals(
                accountResponse,
                result);

        // Balance must remain unchanged.
        assertEquals(
                0,
                new BigDecimal("10000.00")
                        .compareTo(account.getBalance()));

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenDebitAccountNotFound() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.debitAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenDebitAmountIsInvalid() {

        BigDecimal amount =
                BigDecimal.ZERO;

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.debitAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenDebitBalanceIsInsufficient() {

        account.setBalance(
                new BigDecimal("500.00"));

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.debitAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenDebitAccountIsNotActive() {

        account.setStatus(AccountStatus.BLOCKED);

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "DEBIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.debitAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    // ---------------------------------------------------------
    // CREDIT
    // ---------------------------------------------------------

    @Test
    void shouldCreditAccountSuccessfully() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "CREDIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountRepository.saveAndFlush(account))
                .thenReturn(account);

        when(accountOperationRepository.saveAndFlush(
                any(AccountOperation.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.creditAccount(
                        accountId,
                        amount,
                        operationId);

        assertEquals(
                0,
                new BigDecimal("11000.00")
                        .compareTo(account.getBalance()));

        assertEquals(
                accountResponse,
                result);

        verify(accountOperationRepository)
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "CREDIT");

        verify(accountRepository)
                .saveAndFlush(account);

        verify(accountOperationRepository)
                .saveAndFlush(any(AccountOperation.class));

        ArgumentCaptor<AccountOperation> captor =
                ArgumentCaptor.forClass(AccountOperation.class);

        verify(accountOperationRepository)
                .saveAndFlush(captor.capture());

        AccountOperation operation =
                captor.getValue();

        assertEquals(
                accountId,
                operation.getAccountId());

        assertEquals(
                operationId,
                operation.getOperationId());

        assertEquals(
                "CREDIT",
                operation.getOperationType());

        assertEquals(
                0,
                amount.compareTo(operation.getAmount()));

        assertEquals(
                "COMPLETED",
                operation.getStatus());
    }

    @Test
    void shouldReturnExistingAccountWhenCreditOperationAlreadyExists() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        AccountOperation existingOperation =
                new AccountOperation();

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "CREDIT"))
                .thenReturn(Optional.of(existingOperation));

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(accountMapper.toResponse(account))
                .thenReturn(accountResponse);

        AccountResponse result =
                accountService.creditAccount(
                        accountId,
                        amount,
                        operationId);

        assertEquals(
                accountResponse,
                result);

        // Balance must remain unchanged.
        assertEquals(
                0,
                new BigDecimal("10000.00")
                        .compareTo(account.getBalance()));

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenCreditAccountNotFound() {

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> accountService.creditAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository)
                .findById(accountId);

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenCreditAmountIsInvalid() {

        BigDecimal amount =
                BigDecimal.ZERO;

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "CREDIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.creditAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldThrowExceptionWhenCreditAccountIsNotActive() {

        account.setStatus(AccountStatus.BLOCKED);

        BigDecimal amount =
                new BigDecimal("1000.00");

        when(accountOperationRepository
                .findByAccountIdAndOperationIdAndOperationType(
                        accountId,
                        operationId,
                        "CREDIT"))
                .thenReturn(Optional.empty());

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.creditAccount(
                        accountId,
                        amount,
                        operationId));

        verify(accountRepository, never())
                .saveAndFlush(any(Account.class));

        verify(accountOperationRepository, never())
                .saveAndFlush(any(AccountOperation.class));
    }

    @Test
    void shouldRejectGettingAnotherCustomersAccount() {
        UUID anotherCustomerId = UUID.randomUUID();
        account.setCustomerId(anotherCustomerId);

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        doThrow(new AccessDeniedException(
                "You are not authorized to access this customer's resources"))
                .when(customerAuthorizationService)
                .validateCustomerOwnership(anotherCustomerId);

        assertThrows(
                AccessDeniedException.class,
                () -> accountService.getAccountById(accountId));

        verify(accountMapper, never()).toResponse(any(Account.class));
    }

    @Test
    void shouldRejectCreatingAccountForAnotherCustomer() {
        UUID anotherCustomerId = UUID.randomUUID();

        AccountRequest request = new AccountRequest();
        request.setCustomerId(anotherCustomerId);
        request.setAccountNumber("ACC100098");
        request.setAccountType(AccountType.SAVINGS);
        request.setCurrency("INR");
        request.setBalance(new BigDecimal("1000.00"));

        doThrow(new AccessDeniedException(
                "You are not authorized to access this customer's resources"))
                .when(customerAuthorizationService)
                .validateCustomerOwnership(anotherCustomerId);

        assertThrows(
                AccessDeniedException.class,
                () -> accountService.createAccount(request));

        verify(accountRepository, never()).save(any(Account.class));
    }
}