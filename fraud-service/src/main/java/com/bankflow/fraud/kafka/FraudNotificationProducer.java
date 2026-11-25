
package com.bankflow.fraud.kafka;

import com.bankflow.fraud.dto.FraudNotificationEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class FraudNotificationProducer {

    private static final Logger log =
            LoggerFactory.getLogger(FraudNotificationProducer.class);

    private final KafkaTemplate<String, FraudNotificationEvent> kafkaTemplate;
    private final String topic;

    public FraudNotificationProducer(
            @Qualifier("fraudNotificationKafkaTemplate")
            KafkaTemplate<String, FraudNotificationEvent> kafkaTemplate,
            @Value("${kafka.topic.fraud-notifications}") String topic) {

        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(FraudNotificationEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Fraud notification event must not be null");
        }

        // Temporary JSON serialization verification
        try {
            ObjectMapper mapper = new ObjectMapper()
                    .findAndRegisterModules();

            String json = mapper.writeValueAsString(event);

            log.info(
                    "Fraud notification JSON serialization successful: {}",
                    json);

        } catch (Exception exception) {
            log.error(
                    "Fraud notification JSON serialization failed",
                    exception);

            throw new RuntimeException(
                    "Unable to serialize fraud notification event",
                    exception);
        }

        // Publish notification to Kafka
        try {
            kafkaTemplate.send(
                    topic,
                    event.getTransactionId().toString(),
                    event
            ).whenComplete((result, exception) -> {

                if (exception != null) {
                    log.error(
                            "Failed to publish fraud notification. transactionId={}",
                            event.getTransactionId(),
                            exception);
                } else {
                    log.info(
                            "Fraud notification published successfully. topic={}, transactionId={}, decision={}",
                            topic,
                            event.getTransactionId(),
                            event.getStatus());
                }
            });

        } catch (Exception exception) {
            log.error(
                    "Synchronous Kafka notification publishing failure. transactionId={}",
                    event.getTransactionId(),
                    exception);

            throw exception;
        }
    }
}
