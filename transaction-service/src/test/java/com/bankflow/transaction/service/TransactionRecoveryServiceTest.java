package com.bankflow.transaction.service;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.enums.TransactionType;
import com.bankflow.transaction.repository.TransactionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionRecoveryServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountServiceClient accountServiceClient;

    @InjectMocks
    private TransactionRecoveryService transactionRecoveryService;

    private UUID transactionId;
    private UUID sourceAccountId;
    private UUID destinationAccountId;

    private Transaction transaction;

    @BeforeEach
    void setUp() {

        transactionId = UUID.randomUUID();
        sourceAccountId = UUID.randomUUID();
        destinationAccountId = UUID.randomUUID();

        transaction = new Transaction();

        ReflectionTestUtils.setField(
                transaction,
                "id",
                transactionId);

        transaction.setSourceAccountId(
                sourceAccountId);

        transaction.setDestinationAccountId(
                destinationAccountId);

        transaction.setAmount(
                new BigDecimal("1000.00"));

        transaction.setCurrency("INR");

        transaction.setType(
                TransactionType.TRANSFER);

        transaction.setStatus(
                TransactionStatus.PROCESSING);

        transaction.setIdempotencyKey(
                "RECOVERY-TEST-001");
    }

    // ---------------------------------------------------------
    // SUCCESSFUL RECOVERY
    // ---------------------------------------------------------

    @Test
    void shouldRecoverProcessingTransactionSuccessfully() {

        when(transactionRepository.findById(transactionId))
                .thenReturn(Optional.of(transaction));

        when(transactionRepository.saveAndFlush(transaction))
                .thenReturn(transaction);

        transactionRecoveryService.recoverTransaction(
                transactionId);

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        any(AccountAmountRequest.class));

        assertEquals(
                TransactionStatus.COMPLETED,
                transaction.getStatus());

        verify(transactionRepository)
                .saveAndFlush(transaction);
    }

    // ---------------------------------------------------------
    // SAME OPERATION ID
    // ---------------------------------------------------------

    @Test
    void shouldUseSameTransactionIdAsOperationId() {

        when(transactionRepository.findById(transactionId))
                .thenReturn(Optional.of(transaction));

        when(transactionRepository.saveAndFlush(transaction))
                .thenReturn(transaction);

        transactionRecoveryService.recoverTransaction(
                transactionId);

        ArgumentCaptor<AccountAmountRequest> debitCaptor =
                ArgumentCaptor.forClass(
                        AccountAmountRequest.class);

        ArgumentCaptor<AccountAmountRequest> creditCaptor =
                ArgumentCaptor.forClass(
                        AccountAmountRequest.class);

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        debitCaptor.capture());

        verify(accountServiceClient)
                .creditAccount(
                        eq(destinationAccountId),
                        creditCaptor.capture());

        assertEquals(
                transactionId,
                debitCaptor.getValue()
                        .getOperationId());

        assertEquals(
                transactionId,
                creditCaptor.getValue()
                        .getOperationId());
    }

    // ---------------------------------------------------------
    // IGNORE NON-PROCESSING TRANSACTION
    // ---------------------------------------------------------

    @Test
    void shouldIgnoreTransactionWhenItIsNotProcessing() {

        transaction.setStatus(
                TransactionStatus.COMPLETED);

        when(transactionRepository.findById(transactionId))
                .thenReturn(Optional.of(transaction));

        transactionRecoveryService.recoverTransaction(
                transactionId);

        verify(accountServiceClient, never())
                .debitAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(transactionRepository, never())
                .saveAndFlush(any(Transaction.class));
    }

    // ---------------------------------------------------------
    // DEBIT REJECTED
    // ---------------------------------------------------------

    @Test
    void shouldMarkTransactionFailedWhenDebitIsRejected() {

        when(transactionRepository.findById(transactionId))
                .thenReturn(Optional.of(transaction));

        when(accountServiceClient.debitAccount(
                eq(sourceAccountId),
                any(AccountAmountRequest.class)))
                .thenThrow(
                        new HttpClientErrorException(
                                HttpStatus.BAD_REQUEST));

        when(transactionRepository.saveAndFlush(transaction))
                .thenReturn(transaction);

        transactionRecoveryService.recoverTransaction(
                transactionId);

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus());

        verify(accountServiceClient)
                .debitAccount(
                        eq(sourceAccountId),
                        any(AccountAmountRequest.class));

        verify(accountServiceClient, never())
                .creditAccount(
                        any(UUID.class),
                        any(AccountAmountRequest.class));

        verify(transactionRepository)
                .saveAndFlush(transaction);
    }
}