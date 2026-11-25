package com.bankflow.account.service;

import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.entity.Account;
import com.bankflow.account.entity.AccountOperation;
import com.bankflow.account.enums.AccountStatus;
import com.bankflow.account.enums.AccountType;
import com.bankflow.account.repository.AccountOperationRepository;
import com.bankflow.account.repository.AccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AccountServiceConcurrencyIntegrationTest {

    private static final BigDecimal INITIAL_BALANCE =
            new BigDecimal("10000.00");

    private static final BigDecimal OPERATION_AMOUNT =
            new BigDecimal("1000.00");

    private static final BigDecimal EXPECTED_DEBIT_BALANCE =
            new BigDecimal("9000.00");

    private static final BigDecimal EXPECTED_CREDIT_BALANCE =
            new BigDecimal("11000.00");

    private static final int CONCURRENT_REQUEST_COUNT = 2;

    private static final long FUTURE_TIMEOUT_SECONDS = 30;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountOperationRepository accountOperationRepository;

    @Test
    void shouldDebitOnlyOnceWhenSameOperationRunsConcurrently()
            throws Exception {

        // 1. Create an account and retain its owner ID.
        UUID customerId = UUID.randomUUID();

        Account savedAccount = createTestAccount(customerId);

        UUID accountId = savedAccount.getAccountId();
        UUID operationId = UUID.randomUUID();

        // 2. Execute two debit requests with the same operation ID.
        AtomicInteger successfulRequests = new AtomicInteger();

        runConcurrentRequests(
                CONCURRENT_REQUEST_COUNT,
                startLatch -> () -> {
                    startLatch.await();

                    authenticateCustomer(customerId);

                    try {
                        AccountResponse response =
                                accountService.debitAccount(
                                        accountId,
                                        OPERATION_AMOUNT,
                                        operationId);

                        assertNotNull(response);
                        successfulRequests.incrementAndGet();

                        return response;
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                });

        // 3. At least one request must succeed.
        assertTrue(
                successfulRequests.get() >= 1,
                "At least one debit request should succeed");

        // 4. Verify the balance was debited exactly once.
        Account finalAccount =
                accountRepository.findById(accountId)
                        .orElseThrow();

        assertEquals(
                0,
                finalAccount.getBalance()
                        .compareTo(EXPECTED_DEBIT_BALANCE),
                "Balance should reflect exactly one debit");

        // 5. Verify exactly one operation record exists.
        List<AccountOperation> operations =
                findOperations(accountId, operationId);

        assertEquals(1, operations.size());

        AccountOperation operation = operations.get(0);

        assertEquals("DEBIT", operation.getOperationType());
        assertEquals("COMPLETED", operation.getStatus());

        assertEquals(
                0,
                operation.getAmount().compareTo(OPERATION_AMOUNT));
    }

    @Test
    void shouldCreditOnlyOnceWhenSameOperationRunsConcurrently()
            throws Exception {

        // 1. Create an account and retain its owner ID.
        UUID customerId = UUID.randomUUID();

        Account savedAccount = createTestAccount(customerId);

        UUID accountId = savedAccount.getAccountId();
        UUID operationId = UUID.randomUUID();

        // 2. Execute two credit requests with the same operation ID.
        AtomicInteger successfulRequests = new AtomicInteger();

        runConcurrentRequests(
                CONCURRENT_REQUEST_COUNT,
                startLatch -> () -> {
                    startLatch.await();

                    authenticateCustomer(customerId);

                    try {
                        AccountResponse response =
                                accountService.creditAccount(
                                        accountId,
                                        OPERATION_AMOUNT,
                                        operationId);

                        assertNotNull(response);
                        successfulRequests.incrementAndGet();

                        return response;
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                });

        // 3. At least one request must succeed.
        assertTrue(
                successfulRequests.get() >= 1,
                "At least one credit request should succeed");

        // 4. Verify the balance was credited exactly once.
        Account finalAccount =
                accountRepository.findById(accountId)
                        .orElseThrow();

        assertEquals(
                0,
                finalAccount.getBalance()
                        .compareTo(EXPECTED_CREDIT_BALANCE),
                "Balance should reflect exactly one credit");

        // 5. Verify exactly one operation record exists.
        List<AccountOperation> operations =
                findOperations(accountId, operationId);

        assertEquals(1, operations.size());

        AccountOperation operation = operations.get(0);

        assertEquals("CREDIT", operation.getOperationType());
        assertEquals("COMPLETED", operation.getStatus());

        assertEquals(
                0,
                operation.getAmount().compareTo(OPERATION_AMOUNT));
    }

    private Account createTestAccount(UUID customerId) {

        Account account = new Account();

        account.setCustomerId(customerId);

        account.setAccountNumber(
                "TEST"
                        + UUID.randomUUID()
                                .toString()
                                .replace("-", "")
                                .substring(0, 15));

        account.setAccountType(AccountType.SAVINGS);
        account.setCurrency("INR");
        account.setBalance(INITIAL_BALANCE);
        account.setStatus(AccountStatus.ACTIVE);

        return accountRepository.saveAndFlush(account);
    }

    private void authenticateCustomer(UUID customerId) {

        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .issuer("bankflow-auth")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim("customerId", customerId.toString())
                .claim("role", "CUSTOMER")
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt);

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }

    private List<AccountOperation> findOperations(
            UUID accountId,
            UUID operationId) {

        return accountOperationRepository.findAll()
                .stream()
                .filter(operation ->
                        accountId.equals(operation.getAccountId()))
                .filter(operation ->
                        operationId.equals(operation.getOperationId()))
                .toList();
    }

    private void runConcurrentRequests(
            int requestCount,
            TaskFactory taskFactory) throws Exception {

        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(requestCount);

        try {
            List<Future<AccountResponse>> futures =
                    java.util.stream.IntStream.range(0, requestCount)
                            .mapToObj(index ->
                                    executor.submit(
                                            taskFactory.create(startLatch)))
                            .toList();

            // Release both requests together.
            startLatch.countDown();

            for (Future<AccountResponse> future : futures) {
                try {
                    future.get(
                            FUTURE_TIMEOUT_SECONDS,
                            TimeUnit.SECONDS);
                } catch (java.util.concurrent.ExecutionException exception) {
                    // A concurrent duplicate may be rejected by the service.
                    // The final balance and operation assertions verify
                    // that the operation was applied only once.
                }
            }
        } finally {
            executor.shutdown();

            if (!executor.awaitTermination(
                    FUTURE_TIMEOUT_SECONDS,
                    TimeUnit.SECONDS)) {

                executor.shutdownNow();

                if (!executor.awaitTermination(
                        FUTURE_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Executor did not terminate cleanly");
                }
            }
        }
    }

    @FunctionalInterface
    private interface TaskFactory {
        java.util.concurrent.Callable<AccountResponse> create(
                CountDownLatch startLatch);
    }
}