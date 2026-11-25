package com.bankflow.transaction.client;

import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
	    "JWT_SECRET=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
	    "bankflow.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
	})
@ActiveProfiles("test")
class AccountServiceClientRetryTest {

    @Autowired
    private AccountServiceClient accountServiceClient;

    @MockitoBean
    private AccountClient accountClient;

    @Test
    void shouldRetryGetAccountWhenResourceAccessExceptionOccurs()
            throws Exception {

        UUID accountId = UUID.randomUUID();

        AccountResponse response =
                new AccountResponse();

        response.setAccountId(accountId);
        response.setCurrency("INR");
        response.setStatus("ACTIVE");

        when(accountClient.getAccount(accountId))
                .thenThrow(
                        new ResourceAccessException(
                                "Temporary Account Service failure"))
                .thenReturn(response);

        AccountResponse result =
                accountServiceClient.getAccount(accountId);

        assertNotNull(result);

        assertEquals(
                accountId,
                result.getAccountId());

        verify(accountClient, times(2))
                .getAccount(accountId);
    }

    @Test
    void shouldRetryDebitUsingSameOperationId()
            throws Exception {

        UUID accountId = UUID.randomUUID();
        UUID operationId = UUID.randomUUID();

        AccountAmountRequest request =
                new AccountAmountRequest(
                        new BigDecimal("1000.00"),
                        operationId);

        AccountResponse response =
                new AccountResponse();

        response.setAccountId(accountId);
        response.setCurrency("INR");
        response.setStatus("ACTIVE");

        when(accountClient.debitAccount(
                accountId,
                request))
                .thenThrow(
                        new ResourceAccessException(
                                "Temporary Account Service failure"))
                .thenReturn(response);

        AccountResponse result =
                accountServiceClient.debitAccount(
                        accountId,
                        request);

        assertNotNull(result);

        assertEquals(
                accountId,
                result.getAccountId());

        verify(accountClient, times(2))
                .debitAccount(
                        accountId,
                        request);

        assertEquals(
                operationId,
                request.getOperationId());
    }
}