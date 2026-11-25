package com.bankflow.transaction;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.client.FraudServiceClient;
import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.dto.AccountResponse;
import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;
import com.bankflow.transaction.dto.TransactionRequest;
import com.bankflow.transaction.dto.TransactionResponse;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.producer.AuditKafkaProducer;
import com.bankflow.transaction.producer.NotificationProducer;
import com.bankflow.transaction.security.CustomerAuthorizationService;
import com.bankflow.transaction.service.TransactionService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:bankflowidempotencytest",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "JWT_SECRET=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "bankflow.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
@ActiveProfiles("test")
class TransactionIdempotencyConcurrencyTest {

    @Autowired
    private TransactionService transactionService;

    @MockitoBean
    private AccountServiceClient accountServiceClient;

    @MockitoBean
    private FraudServiceClient fraudServiceClient;

    @MockitoBean
    private AuditKafkaProducer auditKafkaProducer;

    @MockitoBean
    private NotificationProducer notificationProducer;

    @MockitoBean
    private CustomerAuthorizationService customerAuthorizationService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnSameTransactionForConcurrentRequests()
            throws Exception {

        String idempotencyKey = UUID.randomUUID().toString();

        UUID sourceAccountId = UUID.randomUUID();
        UUID destinationAccountId = UUID.randomUUID();

        UUID authenticatedCustomerId = UUID.randomUUID();

        TransactionRequest request = new TransactionRequest();
        request.setSourceAccountId(sourceAccountId);
        request.setDestinationAccountId(destinationAccountId);
        request.setAmount(new BigDecimal("1000.00"));
        request.setCurrency("INR");
        request.setType(TransactionType.TRANSFER);
        request.setIdempotencyKey(idempotencyKey);

        AccountResponse sourceAccount = createActiveInrAccount();
        AccountResponse destinationAccount = createActiveInrAccount();

        // Customer identity must match the source account owner.
        sourceAccount.setCustomerId(authenticatedCustomerId);

        when(customerAuthorizationService.getAuthenticatedCustomerId())
                .thenReturn(authenticatedCustomerId);

        doNothing()
                .when(customerAuthorizationService)
                .validateCustomerOwnership(any(UUID.class));

        /*
         * Stub both account lookup methods for both accounts.
         * This also covers the idempotent retry path, which
         * retrieves the existing transaction's source account.
         */
        when(accountServiceClient.getAccount(sourceAccountId))
                .thenReturn(sourceAccount);

        when(accountServiceClient.getAccount(destinationAccountId))
                .thenReturn(destinationAccount);

        when(accountServiceClient.getAccountForTransaction(sourceAccountId))
                .thenReturn(sourceAccount);

        when(accountServiceClient.getAccountForTransaction(destinationAccountId))
                .thenReturn(destinationAccount);

        when(accountServiceClient.debitAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(new AccountResponse());

        when(accountServiceClient.creditAccount(
                any(UUID.class),
                any(AccountAmountRequest.class)))
                .thenReturn(new AccountResponse());

        FraudEvaluationResponse fraudResponse =
                new FraudEvaluationResponse();

        fraudResponse.setDecision("APPROVE");
        fraudResponse.setRiskScore(0);
        fraudResponse.setTriggeredRules(List.of());

        when(fraudServiceClient.evaluateTransaction(
                any(FraudEvaluationRequest.class)))
                .thenReturn(fraudResponse);

        int numberOfRequests = 2;

        ExecutorService executorService =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch startLatch = new CountDownLatch(1);

        List<Future<TransactionResponse>> results = new ArrayList<>();

        try {
            for (int i = 0; i < numberOfRequests; i++) {

                results.add(executorService.submit(() -> {
                    startLatch.await();

                    return transactionService.createTransaction(request);
                }));
            }

            // Release both requests at approximately the same time.
            startLatch.countDown();

            List<TransactionResponse> responses = new ArrayList<>();

            for (Future<TransactionResponse> result : results) {
                responses.add(result.get());
            }

            assertEquals(2, responses.size());

            assertNotNull(responses.get(0).getTransactionId());
            assertNotNull(responses.get(1).getTransactionId());

            assertEquals(
                    responses.get(0).getTransactionId(),
                    responses.get(1).getTransactionId(),
                    "Concurrent requests with the same idempotency key " +
                            "must return the same transaction"
            );

        } finally {
            executorService.shutdownNow();
        }
    }

    private AccountResponse createActiveInrAccount() {

        AccountResponse response = new AccountResponse();

        response.setCustomerId(UUID.randomUUID());
        response.setCurrency("INR");
        response.setStatus("ACTIVE");

        return response;
    }
}