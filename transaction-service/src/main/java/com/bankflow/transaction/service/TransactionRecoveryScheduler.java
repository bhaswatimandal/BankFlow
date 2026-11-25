package com.bankflow.transaction.service;

import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.repository.TransactionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@Profile("!test")
public class TransactionRecoveryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TransactionRecoveryScheduler.class);

    private final TransactionRepository transactionRepository;
    private final TransactionRecoveryService transactionRecoveryService;
    private final Duration staleAfter;

    public TransactionRecoveryScheduler(
            TransactionRepository transactionRepository,
            TransactionRecoveryService transactionRecoveryService,
            @Value("${transaction.recovery.stale-after}")
            Duration staleAfter) {

        this.transactionRepository = transactionRepository;
        this.transactionRecoveryService =
                transactionRecoveryService;
        this.staleAfter = staleAfter;
    }

    @Scheduled(
            fixedDelayString =
                    "${transaction.recovery.interval}")
    public void recoverStaleTransactions() {

        long staleAfterSeconds =
                staleAfter.getSeconds();

        List<Transaction> staleTransactions =
                transactionRepository.findStaleTransactions(
                        TransactionStatus.PROCESSING.name(),
                        staleAfterSeconds);

        log.info(
                "Transaction recovery scheduler found {} stale PROCESSING transactions",
                staleTransactions.size());

        for (Transaction transaction :
                staleTransactions) {

            log.info(
                    "Starting recovery for transaction {}",
                    transaction.getId());

            transactionRecoveryService
                    .recoverTransaction(
                            transaction.getId());
        }
    }
}