package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerIssueKafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(CustomerIssueKafkaConsumer.class);

    private final NotificationService notificationService;

    public CustomerIssueKafkaConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "${kafka.topic.customer-issues}",
            groupId = "${kafka.consumer.group-id.customer-issues}",
            containerFactory = "customerIssueKafkaListenerContainerFactory"
    )
    public void consume(CustomerIssueEvent event) {

        log.info(
                "Received customer issue event. EventId: {}, IssueId: {}, EventType: {}",
                event.getEventId(),
                event.getIssueId(),
                event.getEventType()
        );

        notificationService.processCustomerIssueEvent(event);
    }
}