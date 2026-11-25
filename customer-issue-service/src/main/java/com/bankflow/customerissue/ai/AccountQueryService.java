package com.bankflow.customerissue.ai;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.client.AccountServiceClient;
import com.bankflow.customerissue.client.AccountServiceClient.AccountLookupResponse;

@Service
public class AccountQueryService {

    private static final Logger logger =
            LoggerFactory.getLogger(AccountQueryService.class);

    private final AccountServiceClient accountServiceClient;

    public AccountQueryService(
            AccountServiceClient accountServiceClient) {
        this.accountServiceClient = accountServiceClient;
    }

    public boolean isBalanceQuery(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String normalized = message.toLowerCase(Locale.ROOT);

        return normalized.contains("balance")
                || normalized.contains("how much money")
                || normalized.contains("available funds")
                || normalized.contains("account funds");
    }

    public List<AccountLookupResponse> getAuthorizedAccounts(
            UUID authenticatedCustomerId) {

        if (authenticatedCustomerId == null) {
            throw new IllegalArgumentException(
                    "Authenticated customer ID is required");
        }

        List<AccountLookupResponse> accounts =
                accountServiceClient.getAccountsByCustomerId(
                        authenticatedCustomerId);

        if (accounts == null || accounts.isEmpty()) {
            return List.of();
        }

        List<AccountLookupResponse> authorizedAccounts =
                accounts.stream()
                        .filter(account -> account != null)
                        .filter(account ->
                                authenticatedCustomerId.equals(
                                        account.getCustomerId()))
                        .filter(account ->
                                account.getAccountId() != null)
                        .toList();

        if (authorizedAccounts.size() != accounts.size()) {
            logger.warn(
                    "Some account records were excluded because ownership could not be verified");
        }

        return authorizedAccounts;
    }
}