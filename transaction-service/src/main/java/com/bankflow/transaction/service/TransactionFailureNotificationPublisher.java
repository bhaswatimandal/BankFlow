
package com.bankflow.transaction.service;

import com.bankflow.transaction.client.AccountServiceClient;
import com.bankflow.transaction.dto.AccountResponse;
import com.bankflow.transaction.dto.NotificationEvent;
import com.bankflow.transaction.entity.Transaction;
import com.bankflow.transaction.producer.NotificationProducer;
import com.bankflow.transaction.utils.NotificationConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class TransactionFailureNotificationPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TransactionFailureNotificationPublisher.class);

    private final AccountServiceClient accountServiceClient;
    private final NotificationProducer notificationProducer;

    public TransactionFailureNotificationPublisher(
            AccountServiceClient accountServiceClient,
            NotificationProducer notificationProducer) {

        this.accountServiceClient = accountServiceClient;
        this.notificationProducer = notificationProducer;
    }

    public void publishFailureNotification(Transaction transaction) {

        try {
            AccountResponse sourceAccount =
                    accountServiceClient.getAccountForTransaction(
                            transaction.getSourceAccountId());

            NotificationEvent event = new NotificationEvent();

            event.setEventId(UUID.randomUUID());
            event.setNotificationType(
                    NotificationConstants.TRANSACTION_FAILED);
            event.setCustomerId(sourceAccount.getCustomerId());
            event.setTransactionId(transaction.getId());
            event.setAmount(transaction.getAmount());
            event.setCurrency(transaction.getCurrency());
            event.setTransactionType(transaction.getType().name());
            event.setStatus(transaction.getStatus().name());
            event.setTimestamp(Instant.now());

            notificationProducer.publishNotificationEvent(event);

            log.info(
                    "Transaction failure notification submitted: transactionId={}",
                    transaction.getId());

        } catch (Exception exception) {

            log.error(
                    "Failed to publish transaction failure notification: transactionId={}",
                    transaction.getId(),
                    exception);
        }
    }
}
