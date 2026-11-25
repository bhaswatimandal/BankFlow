package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationKafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationKafkaConsumer.class);

    private final NotificationService notificationService;

    public NotificationKafkaConsumer(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "${kafka.topic.notification}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "notificationKafkaListenerContainerFactory")
    public void consume(NotificationEvent notificationEvent) {

        log.info(
                "Notification event received. eventId={}, notificationType={}, customerId={}",
                notificationEvent.getEventId(),
                notificationEvent.getNotificationType(),
                notificationEvent.getCustomerId());

        notificationService.processNotificationEvent(
                notificationEvent);

        log.info(
                "Notification event processed successfully. eventId={}",
                notificationEvent.getEventId());
    }
}