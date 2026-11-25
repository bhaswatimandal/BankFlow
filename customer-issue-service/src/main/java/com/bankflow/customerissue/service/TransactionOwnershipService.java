package com.bankflow.customerissue.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.client.AccountServiceClient;
import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;
import com.bankflow.customerissue.client.TransactionServiceClient;
import com.bankflow.customerissue.dto.TransactionLookupResponse;
import com.bankflow.customerissue.exception.TransactionServiceException;

@Service
public class TransactionOwnershipService {

    private static final Logger logger =
            LoggerFactory.getLogger(TransactionOwnershipService.class);

    private static final int MIN_RECENT_TRANSACTION_LIMIT = 1;
    private static final int MAX_RECENT_TRANSACTION_LIMIT = 10;

    private final TransactionServiceClient transactionServiceClient;
    private final AccountServiceClient accountServiceClient;

    public TransactionOwnershipService(
            TransactionServiceClient transactionServiceClient,
            AccountServiceClient accountServiceClient) {

        this.transactionServiceClient = transactionServiceClient;
        this.accountServiceClient = accountServiceClient;
    }

    public TransactionLookupResponse getAuthorizedTransaction(
            UUID customerId, UUID transactionId) {

        validateCustomerId(customerId);
        validateTransactionId(transactionId);

        TransactionLookupResponse transaction =
                transactionServiceClient.getTransactionById(transactionId);

        List<AccountLookupResponse> accounts =
                getVerifiedCustomerAccounts(customerId);

        if (!ownsTransaction(accounts, transaction)) {

            logger.warn("Transaction ownership verification failed");

            throw new TransactionServiceException(
                    "Transaction not found or unavailable");
        }

        logger.debug("Transaction ownership verification succeeded");

        return transaction;
    }

    public List<TransactionLookupResponse> getRecentAuthorizedTransactions(
            UUID customerId, int limit) {

        validateCustomerId(customerId);
        validateLimit(limit);

        List<AccountLookupResponse> accounts =
                getVerifiedCustomerAccounts(customerId);

        if (accounts.isEmpty()) {

            logger.debug("No verified accounts found for the customer");

            return List.of();
        }

        List<UUID> accountIds = accounts.stream()
                .map(AccountLookupResponse::getAccountId)
                .distinct()
                .toList();

        if (accountIds.isEmpty()) {
            return List.of();
        }

        List<TransactionLookupResponse> transactions =
                transactionServiceClient.getRecentTransactions(
                        accountIds, limit);

        if (transactions == null || transactions.isEmpty()) {
            return List.of();
        }

        List<TransactionLookupResponse> authorizedTransactions =
                transactions.stream()
                        .filter(transaction -> transaction != null)
                        .filter(transaction ->
                                ownsTransaction(accounts, transaction))
                        .toList();

        if (authorizedTransactions.size() != transactions.size()) {
            logger.warn(
                    "Some transactions were excluded because ownership could not be verified");
        }

        logger.debug(
                "Retrieved {} authorized recent transactions",
                authorizedTransactions.size());

        return authorizedTransactions;
    }

    private List<AccountLookupResponse> getVerifiedCustomerAccounts(
            UUID customerId) {

        List<AccountLookupResponse> accounts =
                accountServiceClient.getAccountsByCustomerId(customerId);

        if (accounts == null || accounts.isEmpty()) {
            return List.of();
        }

        List<AccountLookupResponse> verifiedAccounts = accounts.stream()
                .filter(account -> account != null)
                .filter(account ->
                        customerId.equals(account.getCustomerId()))
                .filter(account -> account.getAccountId() != null)
                .toList();

        if (verifiedAccounts.size() != accounts.size()) {
            logger.warn(
                    "Some accounts were excluded because ownership could not be verified");
        }

        return verifiedAccounts;
    }

    private boolean ownsTransaction(
            List<AccountLookupResponse> accounts,
            TransactionLookupResponse transaction) {

        if (accounts == null || transaction == null) {
            return false;
        }

        return accounts.stream()
                .anyMatch(account -> {

                    UUID accountId = account.getAccountId();

                    return accountId.equals(
                            transaction.getSourceAccountId())
                            || accountId.equals(
                                    transaction.getDestinationAccountId());
                });
    }

    private void validateCustomerId(UUID customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null");
        }
    }

    private void validateTransactionId(UUID transactionId) {

        if (transactionId == null) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be null");
        }
    }

    private void validateLimit(int limit) {

        if (limit < MIN_RECENT_TRANSACTION_LIMIT
                || limit > MAX_RECENT_TRANSACTION_LIMIT) {

            throw new IllegalArgumentException(
                    "Recent transaction limit must be between 1 and 10");
        }
    }
}