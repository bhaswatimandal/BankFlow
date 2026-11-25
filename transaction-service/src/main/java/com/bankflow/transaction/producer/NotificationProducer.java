package com.bankflow.transaction.producer;

import com.bankflow.transaction.dto.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class NotificationProducer {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationProducer.class);

    private final KafkaTemplate<String, NotificationEvent>
            kafkaTemplate;

    private final String notificationTopic;

    public NotificationProducer(
            KafkaTemplate<String, NotificationEvent> kafkaTemplate,
            @Value("${kafka.topic.notification}")
            String notificationTopic) {

        this.kafkaTemplate = kafkaTemplate;
        this.notificationTopic = notificationTopic;
    }

    public void publishNotificationEvent(
            NotificationEvent notificationEvent) {

        String messageKey =
                notificationEvent.getCustomerId().toString();

        log.info(
                "Publishing notification event. eventId={}, notificationType={}, customerId={}",
                notificationEvent.getEventId(),
                notificationEvent.getNotificationType(),
                notificationEvent.getCustomerId()
        );

        kafkaTemplate
                .send(
                        notificationTopic,
                        messageKey,
                        notificationEvent
                )
                .whenComplete((result, exception) -> {

                    if (exception != null) {

                        log.error(
                                "Failed to publish notification event. eventId={}, notificationType={}",
                                notificationEvent.getEventId(),
                                notificationEvent.getNotificationType(),
                                exception
                        );

                        return;
                    }

                    log.info(
                            "Notification event published successfully. eventId={}, partition={}, offset={}",
                            notificationEvent.getEventId(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                });
    }
}