package com.bankflow.account.controller;

import com.bankflow.account.dto.AccountAmountRequest;
import com.bankflow.account.dto.AccountRequest;
import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.dto.AccountStatusRequest;
import com.bankflow.account.dto.OpenAccountRequest;
import com.bankflow.account.dto.RecipientAccountResponse;
import com.bankflow.account.exception.AccountNotFoundException;
import com.bankflow.account.service.AccountService;
import com.bankflow.account.utils.AccountConstants;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(AccountConstants.ACCOUNT_API_PATH)
public class AccountController {
	  private static final Logger log =
	            LoggerFactory.getLogger(AccountController.class);

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    /**
     * Opens a new account for the authenticated customer.
     */
    /**
     * Opens a new account for the authenticated customer.
     */
    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(
            @Valid @RequestBody OpenAccountRequest request) {

        AccountResponse response =
                accountService.openAccount(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    /**
     * Retrieves an account by its ID.
     */
    @GetMapping(AccountConstants.ACCOUNT_ID_PATH)
    public ResponseEntity<AccountResponse> getAccountById(
            @PathVariable UUID accountId) {
    	   log.info("GET_ACCOUNT_BY_ID endpoint called. accountId={}", accountId);
        AccountResponse response =
                accountService.getAccountById(accountId);

        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all accounts belonging to a customer.
     */
    @GetMapping(AccountConstants.CUSTOMER_ID_PATH)
    public ResponseEntity<List<AccountResponse>> getAccountsByCustomerId(
            @PathVariable UUID customerId) {

        List<AccountResponse> response =
                accountService.getAccountsByCustomerId(customerId);

        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves the balance information for an account.
     */
    @GetMapping(AccountConstants.BALANCE_PATH)
    public ResponseEntity<AccountResponse> getAccountBalance(
            @PathVariable UUID accountId) {

        AccountResponse response =
                accountService.getAccountBalance(accountId);

        return ResponseEntity.ok(response);
    }

    /**
     * Updates the status of an account.
     */
    @PutMapping(AccountConstants.STATUS_PATH)
    public ResponseEntity<AccountResponse> updateAccountStatus(
            @PathVariable UUID accountId,
            @Valid @RequestBody AccountStatusRequest request) {

        AccountResponse response =
                accountService.updateAccountStatus(
                        accountId,
                        request.getStatus());

        return ResponseEntity.ok(response);
    }

    /**
     * Debits an amount from an account.
     */
    @PostMapping(AccountConstants.DEBIT_PATH)
    public ResponseEntity<AccountResponse> debitAccount(
            @PathVariable UUID accountId,
            @Valid @RequestBody AccountAmountRequest request) {

        AccountResponse response =
                accountService.debitAccount(
                        accountId,
                        request.getAmount(),
                        request.getOperationId());

        return ResponseEntity.ok(response);
    }

    /**
     * Credits an amount to an account.
     */
    @PostMapping(AccountConstants.CREDIT_PATH)
    public ResponseEntity<AccountResponse> creditAccount(
            @PathVariable UUID accountId,
            @Valid @RequestBody AccountAmountRequest request) {

        AccountResponse response =
                accountService.creditAccount(
                        accountId,
                        request.getAmount(),
                        request.getOperationId());

        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/internal/{accountId}")
    public ResponseEntity<AccountResponse> getAccountForTransaction(
            @PathVariable UUID accountId) {

        AccountResponse response =
                accountService.getAccountForInternalTransaction(accountId);

        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/admin/count")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Long> getTotalAccountCount() {
        try {
            long count = accountService.getTotalAccountCount();
            return ResponseEntity.ok(count);
        } catch (Exception ex) {
            log.error("Failed to fetch total account count", ex);
            throw ex;
        }
    }
    
    @GetMapping(AccountConstants.ACCOUNT_NUMBER_PATH)
    public ResponseEntity<RecipientAccountResponse> getAccountByAccountNumber(
            @PathVariable String accountNumber) {

        try {
            log.info("Recipient account lookup requested");

            RecipientAccountResponse response =
                    accountService.getAccountByAccountNumber(accountNumber);

            return ResponseEntity.ok(response);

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
    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccountResponse>> getAllAccounts() {
        try {
            log.info("ADMIN requested all accounts");

            List<AccountResponse> accounts =
                    accountService.getAllAccounts();

            return ResponseEntity.ok(accounts);

        } catch (Exception ex) {
            log.error("Failed to fetch all accounts", ex);
            throw ex;
        }
    }
   
}