package com.bankflow.transaction.client;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Service
public class AccountServiceClient {

    private static final Logger log =
            LoggerFactory.getLogger(AccountServiceClient.class);

    private final AccountClient accountClient;
    
    private final String internalServiceKey;

    public AccountServiceClient(
            AccountClient accountClient,
            @Value("${bankflow.security.internal-service-key}")
            String internalServiceKey) {

        this.accountClient = accountClient;
        this.internalServiceKey = internalServiceKey;
    }

    @Retry(name = "accountService")
    @CircuitBreaker(name = "accountService")
    public AccountResponse getAccount(UUID accountId) {

        log.debug("Calling Account Service to get account");

        AccountResponse response =
                accountClient.getAccount(accountId);

        log.debug("Account Service get account call successful");

        return response;
    }

    @Retry(name = "accountService")
    @CircuitBreaker(name = "accountService")
    public AccountResponse debitAccount(
            UUID accountId,
            AccountAmountRequest request) {

        log.info("Calling Account Service for debit");

        AccountResponse response =
                accountClient.debitAccount(
                        accountId,
                        request);

        log.info("Account Service debit successful");

        return response;
    }

    @Retry(name = "accountService")
    @CircuitBreaker(name = "accountService")
    public AccountResponse creditAccount(
            UUID accountId,
            AccountAmountRequest request) {

        log.info("Calling Account Service for credit");

        AccountResponse response =
                accountClient.creditAccount(
                        accountId,
                        request);

        log.info("Account Service credit successful");

        return response;
    }

    @Retry(name = "accountService")
    @CircuitBreaker(name = "accountService")
    public List<AccountResponse> getAccountsByCustomerId(
            UUID customerId) {

        log.debug("Calling Account Service to retrieve customer accounts");

        return accountClient.getAccountsByCustomerId(customerId);
    }
    
    @Retry(name = "accountService")
    @CircuitBreaker(name = "accountService")
    public AccountResponse getAccountForTransaction(UUID accountId) {

        log.debug(
                "Calling Account Service for internal account lookup");

        AccountResponse response =
                accountClient.getAccountForTransaction(
                        accountId,
                        internalServiceKey);

        log.debug(
                "Account Service internal account lookup successful");

        return response;
    }
}