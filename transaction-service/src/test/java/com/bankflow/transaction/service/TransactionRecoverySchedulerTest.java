package com.bankflow.transaction.service;

import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.repository.TransactionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class TransactionRecoverySchedulerTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransactionRecoveryService transactionRecoveryService;

    private TransactionRecoveryScheduler scheduler;

    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);

        scheduler =
                new TransactionRecoveryScheduler(
                        transactionRepository,
                        transactionRecoveryService,
                        Duration.ofSeconds(30));
    }

    @Test
    void shouldRecoverAllStaleTransactions() {

        UUID transactionId1 =
                UUID.randomUUID();

        UUID transactionId2 =
                UUID.randomUUID();

        Transaction transaction1 =
                new Transaction();

        Transaction transaction2 =
                new Transaction();

        org.springframework.test.util.ReflectionTestUtils.setField(
                transaction1,
                "id",
                transactionId1);

        org.springframework.test.util.ReflectionTestUtils.setField(
                transaction2,
                "id",
                transactionId2);

        when(transactionRepository.findStaleTransactions(
                TransactionStatus.PROCESSING.name(),
                30L))
                .thenReturn(
                        List.of(
                                transaction1,
                                transaction2));

        scheduler.recoverStaleTransactions();

        verify(transactionRepository)
                .findStaleTransactions(
                        TransactionStatus.PROCESSING.name(),
                        30L);

        verify(transactionRecoveryService)
                .recoverTransaction(transactionId1);

        verify(transactionRecoveryService)
                .recoverTransaction(transactionId2);
    }

    @Test
    void shouldDoNothingWhenNoStaleTransactionsExist() {

        when(transactionRepository.findStaleTransactions(
                TransactionStatus.PROCESSING.name(),
                30L))
                .thenReturn(
                        List.of());

        scheduler.recoverStaleTransactions();

        verify(transactionRepository)
                .findStaleTransactions(
                        TransactionStatus.PROCESSING.name(),
                        30L);

        verifyNoInteractions(
                transactionRecoveryService);
    }
}