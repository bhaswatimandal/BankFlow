package com.bankflow.account.service;

import com.bankflow.account.dto.AccountRequest;
import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.dto.OpenAccountRequest;
import com.bankflow.account.dto.RecipientAccountResponse;
import com.bankflow.account.entity.Account;
import com.bankflow.account.entity.AccountOperation;
import com.bankflow.account.enums.AccountStatus;
import com.bankflow.account.exception.AccountNotFoundException;
import com.bankflow.account.repository.AccountOperationRepository;
import com.bankflow.account.repository.AccountRepository;
import com.bankflow.account.utils.AccountConstants;
import com.bankflow.account.utils.AccountMapper;
import com.bankflow.account.utils.AccountNumberGenerator;
import com.bankflow.account.utils.AccountValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountServiceImpl implements AccountService {

    private static final Logger log =
            LoggerFactory.getLogger(AccountServiceImpl.class);

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final AccountOperationRepository accountOperationRepository;
    private final CustomerAuthorizationService customerAuthorizationService;

    public AccountServiceImpl(
            AccountRepository accountRepository,
            AccountMapper accountMapper,
            AccountOperationRepository accountOperationRepository,
            CustomerAuthorizationService customerAuthorizationService) {

        this.accountRepository = accountRepository;
        this.accountMapper = accountMapper;
        this.accountOperationRepository = accountOperationRepository;
        this.customerAuthorizationService = customerAuthorizationService;
    }

    @Override
    @Transactional
    public AccountResponse createAccount(AccountRequest request) {

        UUID authenticatedCustomerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        log.info(
                "Account creation requested for authenticated customer. customerId={}",
                authenticatedCustomerId);

        // Reject attempts to create an account for another customer.
        customerAuthorizationService.validateCustomerOwnership(
                request.getCustomerId());

        if (accountRepository.existsByAccountNumber(
                request.getAccountNumber())) {

            log.warn(
                    "Account creation rejected because account number already exists.");

            throw new IllegalArgumentException(
                    AccountConstants.ACCOUNT_NUMBER_ALREADY_EXISTS_MESSAGE);
        }

        AccountValidator.validateBalance(request.getBalance());

        Account account = accountMapper.toEntity(request);

        // Never trust the customer ID supplied by the request body.
        account.setCustomerId(authenticatedCustomerId);
        account.setStatus(AccountStatus.ACTIVE);

        Account savedAccount = accountRepository.save(account);

        log.info(
                "Account created successfully. accountId={}, customerId={}",
                savedAccount.getAccountId(),
                authenticatedCustomerId);

        return accountMapper.toResponse(savedAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccountById(UUID accountId) {

        log.debug("Fetching account. accountId={}", accountId);

        Account account = getAuthorizedAccount(accountId);

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByCustomerId(UUID customerId) {

        log.debug(
                "Fetching accounts for customer. customerId={}",
                customerId);

        customerAuthorizationService.validateCustomerOwnership(customerId);

        return accountRepository.findByCustomerId(customerId)
                .stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccountBalance(UUID accountId) {

        log.debug("Fetching account balance. accountId={}", accountId);

        Account account = getAuthorizedAccount(accountId);

        return accountMapper.toResponse(account);
    }

    @Override
    @Transactional
    public AccountResponse updateAccountStatus(
            UUID accountId,
            AccountStatus status) {

        log.info(
                "Updating account status. accountId={}, newStatus={}",
                accountId,
                status);

        Account account = getAuthorizedAccount(accountId);

        account.setStatus(status);

        Account updatedAccount = accountRepository.saveAndFlush(account);

        log.info(
                "Account status updated successfully. accountId={}, status={}",
                accountId,
                status);

        return accountMapper.toResponse(updatedAccount);
    }

    @Override
    @Transactional
    public AccountResponse debitAccount(
            UUID accountId,
            BigDecimal amount,
            UUID operationId) {

        log.info(
                "Debit requested for account. accountId={}, operationId={}",
                accountId,
                operationId);

        // Authorize before checking idempotency or returning account state.
        Account account = getAuthorizedAccount(accountId);

        Optional<AccountOperation> existingOperation =
                accountOperationRepository
                        .findByAccountIdAndOperationIdAndOperationType(
                                accountId,
                                operationId,
                                AccountConstants.OPERATION_TYPE_DEBIT);

        /*
         * Idempotency check: do not apply the same debit twice.
         */
        if (existingOperation.isPresent()) {

            log.info(
                    "Duplicate debit operation detected. accountId={}, operationId={}",
                    accountId,
                    operationId);

            return accountMapper.toResponse(account);
        }

        AccountValidator.validateAccountIsActive(account.getStatus());
        AccountValidator.validateDebitAmount(amount);
        AccountValidator.validateSufficientBalance(
                account.getBalance(),
                amount);

        /*
         * @Version on Account protects concurrent balance updates.
         */
        account.setBalance(account.getBalance().subtract(amount));

        Account updatedAccount = accountRepository.saveAndFlush(account);

        /*
         * Record the operation in the same database transaction.
         */
        AccountOperation operation = new AccountOperation();
        operation.setAccountId(accountId);
        operation.setOperationId(operationId);
        operation.setOperationType(AccountConstants.OPERATION_TYPE_DEBIT);
        operation.setAmount(amount);
        operation.setStatus(AccountConstants.OPERATION_STATUS_COMPLETED);

        accountOperationRepository.saveAndFlush(operation);

        log.info(
                "Debit completed successfully. accountId={}, operationId={}",
                accountId,
                operationId);

        return accountMapper.toResponse(updatedAccount);
    }

    @Override
    @Transactional
    public AccountResponse creditAccount(
            UUID accountId,
            BigDecimal amount,
            UUID operationId) {

        log.info(
                "Credit requested for account. accountId={}, operationId={}",
                accountId,
                operationId);

        try {
            // Fetch the destination account without requiring the
            // destination customer's ID to match the initiating customer's JWT.
            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new AccountNotFoundException(
                            AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE));

            // Idempotency check: prevent duplicate credits.
            Optional<AccountOperation> existingOperation =
                    accountOperationRepository
                            .findByAccountIdAndOperationIdAndOperationType(
                                    accountId,
                                    operationId,
                                    AccountConstants.OPERATION_TYPE_CREDIT);

            if (existingOperation.isPresent()) {
                log.info(
                        "Duplicate credit operation detected. accountId={}, operationId={}",
                        accountId,
                        operationId);

                return accountMapper.toResponse(account);
            }

            // Validate account status and credit amount.
            AccountValidator.validateAccountIsActive(account.getStatus());
            AccountValidator.validateCreditAmount(amount);

            // Update balance.
            account.setBalance(account.getBalance().add(amount));

            Account updatedAccount = accountRepository.saveAndFlush(account);

            // Persist the operation for idempotency.
            AccountOperation operation = new AccountOperation();
            operation.setAccountId(accountId);
            operation.setOperationId(operationId);
            operation.setOperationType(
                    AccountConstants.OPERATION_TYPE_CREDIT);
            operation.setAmount(amount);
            operation.setStatus(
                    AccountConstants.OPERATION_STATUS_COMPLETED);

            accountOperationRepository.saveAndFlush(operation);

            log.info(
                    "Credit completed successfully. accountId={}, operationId={}",
                    accountId,
                    operationId);

            return accountMapper.toResponse(updatedAccount);

        } catch (AccountNotFoundException exception) {
            log.warn("Credit failed: account not found. accountId={}", accountId);
            throw exception;

        } catch (RuntimeException exception) {
            log.error(
                    "Credit failed. accountId={}, operationId={}",
                    accountId,
                    operationId,
                    exception);
            throw exception;
        }
    }

    /**
     * Retrieves an account only when the authenticated customer owns it.
     */
    private Account getAuthorizedAccount(UUID accountId) {

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE));

        customerAuthorizationService.validateCustomerOwnership(
                account.getCustomerId());

        return account;
    }
    
    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccountForInternalTransaction(UUID accountId) {

        log.debug(
                "Fetching account for internal transaction. accountId={}",
                accountId);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE));

        return accountMapper.toResponse(account);
    }
    
    @Override
    @Transactional(readOnly = true)
    public long getTotalAccountCount() {
        try {
            return accountRepository.count();
        } catch (Exception ex) {
            log.error("Failed to retrieve total account count", ex);
            throw ex;
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public RecipientAccountResponse getAccountByAccountNumber(
            String accountNumber) {

        try {
            if (accountNumber == null || accountNumber.isBlank()) {
                throw new IllegalArgumentException(
                        "Account number cannot be blank");
            }

            Account account = accountRepository
                    .findByAccountNumber(accountNumber)
                    .orElseThrow(() -> new AccountNotFoundException(
                            AccountConstants.ACCOUNT_NOT_FOUND_MESSAGE));

            if (account.getStatus() != AccountStatus.ACTIVE) {
                throw new IllegalArgumentException(
                        "Recipient account is not active");
            }

            RecipientAccountResponse response =
                    new RecipientAccountResponse();

            response.setAccountId(account.getAccountId());
            response.setCurrency(account.getCurrency());
            response.setStatus(account.getStatus().name());

            return response;

        } catch (AccountNotFoundException | IllegalArgumentException exception) {
            log.error("Recipient account lookup failed: {}",
                    exception.getMessage());
            throw exception;
        } catch (Exception exception) {
            log.error("Unexpected error during recipient account lookup",
                    exception);
            throw exception;
        }
    }
    
    @Override
    @Transactional
    public AccountResponse openAccount(OpenAccountRequest request) {

        UUID customerId =
                customerAuthorizationService.getAuthenticatedCustomerId();

        String accountNumber;

        do {
            accountNumber = AccountNumberGenerator.generateAccountNumber();
        } while (accountRepository.existsByAccountNumber(accountNumber));

        Account account = new Account();

        account.setCustomerId(customerId);
        account.setAccountNumber(accountNumber);
        account.setAccountType(request.getAccountType());
        account.setCurrency("INR");
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);

        Account savedAccount = accountRepository.save(account);

        log.info(
                "Account opened successfully. accountId={}, customerId={}",
                savedAccount.getAccountId(),
                customerId
        );

        return accountMapper.toResponse(savedAccount);
    }
    @Override
    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts() {
        try {
            log.info("Fetching all accounts for ADMIN");

            return accountRepository.findAll()
                    .stream()
                    .map(accountMapper::toResponse)
                    .toList();

        } catch (Exception ex) {
            log.error("Failed to retrieve all accounts", ex);
            throw ex;
        }
    }
}
