
package com.bankflow.transaction.client;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;

@HttpExchange("/api/v1/accounts")
public interface AccountClient {

    @GetExchange("/{accountId}")
    AccountResponse getAccount(
            @PathVariable UUID accountId);

    @PostExchange("/{accountId}/debit")
    AccountResponse debitAccount(
            @PathVariable UUID accountId,
            @RequestBody AccountAmountRequest request);

    @PostExchange("/{accountId}/credit")
    AccountResponse creditAccount(
            @PathVariable UUID accountId,
            @RequestBody AccountAmountRequest request);

    @GetExchange("/customer/{customerId}")
    List<AccountResponse> getAccountsByCustomerId(
            @PathVariable UUID customerId);

    @GetExchange("/internal/{accountId}")
    AccountResponse getAccountForTransaction(
            @PathVariable UUID accountId,
            @RequestHeader("X-Internal-Service-Key") String serviceKey);
}