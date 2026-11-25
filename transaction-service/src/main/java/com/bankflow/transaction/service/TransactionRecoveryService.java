package com.bankflow.transaction.service;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.dto.AccountAmountRequest;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.enums.TransactionStatus;
import com.bankflow.transaction.exception.TransactionNotFoundException;
import com.bankflow.transaction.repository.TransactionRepository;
import com.bankflow.transaction.utils.TransactionConstants;
import com.bankflow.transaction.utils.TransactionValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import java.util.UUID;

@Service
public class TransactionRecoveryService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TransactionRecoveryService.class);

    private final TransactionRepository transactionRepository;
    private final AccountServiceClient accountServiceClient;
    private final TransactionFailureNotificationPublisher
    transactionFailureNotificationPublisher;

    public TransactionRecoveryService(
            TransactionRepository transactionRepository,
            AccountServiceClient accountServiceClient,
            TransactionFailureNotificationPublisher
            transactionFailureNotificationPublisher) {

        this.transactionRepository = transactionRepository;
        this.accountServiceClient = accountServiceClient;
        this.transactionFailureNotificationPublisher =
                transactionFailureNotificationPublisher;
    }

    public void recoverTransaction(UUID transactionId) {

        log.info(
                "Attempting recovery for transaction {}",
                transactionId);

        Transaction transaction =
                transactionRepository.findById(transactionId)
                        .orElseThrow(() ->
                                new TransactionNotFoundException(
                                        TransactionConstants
                                                .TRANSACTION_NOT_FOUND_MESSAGE));

        /*
         * Recovery should only operate on PROCESSING transactions.
         */
        if (transaction.getStatus()
                != TransactionStatus.PROCESSING) {

            log.info(
                    "Skipping transaction {} because status is {}",
                    transactionId,
                    transaction.getStatus());

            return;
        }

        UUID operationId =
                transaction.getId();

        // ---------------------------------------------------------
        // 1. Retry debit using the same operation ID
        // ---------------------------------------------------------

        try {

            AccountAmountRequest debitRequest =
                    new AccountAmountRequest(
                            transaction.getAmount(),
                            operationId);

            accountServiceClient.debitAccount(
                    transaction.getSourceAccountId(),
                    debitRequest);

            log.info(
                    "Recovery debit completed or was already processed for transaction {}",
                    transactionId);

        } catch (HttpClientErrorException exception) {

            log.warn(
                    "Recovery debit was rejected for transaction {}",
                    transactionId,
                    exception);

            markTransactionAsFailed(
                    transaction);

            return;

        } catch (Exception exception) {

            log.warn(
                    "Recovery debit could not be confirmed for transaction {}. " +
                    "Transaction will remain PROCESSING.",
                    transactionId,
                    exception);

            return;
        }

        // ---------------------------------------------------------
        // 2. Retry credit using the same operation ID
        // ---------------------------------------------------------

        try {

            AccountAmountRequest creditRequest =
                    new AccountAmountRequest(
                            transaction.getAmount(),
                            operationId);

            accountServiceClient.creditAccount(
                    transaction.getDestinationAccountId(),
                    creditRequest);

            log.info(
                    "Recovery credit completed or was already processed for transaction {}",
                    transactionId);

        } catch (HttpClientErrorException exception) {

            log.warn(
                    "Recovery credit was rejected for transaction {}. " +
                    "Transaction will remain PROCESSING.",
                    transactionId,
                    exception);

            return;

        } catch (Exception exception) {

            log.warn(
                    "Recovery credit could not be confirmed for transaction {}. " +
                    "Transaction will remain PROCESSING.",
                    transactionId,
                    exception);

            return;
        }

        // ---------------------------------------------------------
        // 3. Both operations are confirmed
        // ---------------------------------------------------------

        TransactionValidator.validateStatusTransition(
                transaction.getStatus(),
                TransactionStatus.COMPLETED);

        transaction.setStatus(
                TransactionStatus.COMPLETED);

        transactionRepository.saveAndFlush(
                transaction);

        log.info(
                "Transaction {} successfully recovered and marked COMPLETED",
                transactionId);
    }

    private void markTransactionAsFailed(
            Transaction transaction) {

        TransactionValidator.validateStatusTransition(
                transaction.getStatus(),
                TransactionStatus.FAILED);

        transaction.setStatus(
                TransactionStatus.FAILED);

        transactionRepository.saveAndFlush(
                transaction);
        transactionFailureNotificationPublisher
        .publishFailureNotification(transaction);

        log.info(
                "Transaction {} marked FAILED during recovery",
                transaction.getId());
    }
}