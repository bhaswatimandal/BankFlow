package com.bankflow.account.service;

import com.bankflow.account.dto.AccountRequest;
import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.dto.OpenAccountRequest;
import com.bankflow.account.dto.RecipientAccountResponse;
import com.bankflow.account.enums.AccountStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface AccountService {

    AccountResponse createAccount(AccountRequest request);

    AccountResponse getAccountById(UUID accountId);

    List<AccountResponse> getAccountsByCustomerId(UUID customerId);

    AccountResponse getAccountBalance(UUID accountId);

    AccountResponse updateAccountStatus(
            UUID accountId,
            AccountStatus status);

    AccountResponse debitAccount(
            UUID accountId,
            BigDecimal amount,
            UUID operationId);

    AccountResponse creditAccount(
            UUID accountId,
            BigDecimal amount,
            UUID operationId);

	AccountResponse getAccountForInternalTransaction(UUID accountId);
	List<AccountResponse> getAllAccounts();
	
	long getTotalAccountCount();
	
	RecipientAccountResponse getAccountByAccountNumber(String accountNumber);
	
	AccountResponse openAccount(OpenAccountRequest request);
}