
package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.service.NotificationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class FraudNotificationKafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(FraudNotificationKafkaConsumer.class);

    private final NotificationService notificationService;

    public FraudNotificationKafkaConsumer(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "${kafka.topic.fraud-notifications}",
            groupId = "${kafka.consumer.group-id.fraud-notifications}",
            containerFactory = "notificationKafkaListenerContainerFactory"
    )
    public void consume(NotificationEvent event) {

        if (event == null) {
            log.warn("Received null fraud notification event");
            return;
        }

        log.info(
                "Fraud notification event received. eventId={}, transactionId={}, customerId={}, notificationType={}",
                event.getEventId(),
                event.getTransactionId(),
                event.getCustomerId(),
                event.getNotificationType()
        );

        try {
            notificationService.processNotificationEvent(event);

            log.info(
                    "Fraud notification processed successfully. eventId={}",
                    event.getEventId()
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to process fraud notification. eventId={}",
                    event.getEventId(),
                    exception
            );

            throw exception;
        }
    }
}
