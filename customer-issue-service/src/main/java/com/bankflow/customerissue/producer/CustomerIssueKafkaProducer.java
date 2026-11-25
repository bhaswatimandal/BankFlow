package com.bankflow.customerissue.producer;

import com.bankflow.customerissue.dto.CustomerIssueEvent;
import com.fasterxml.jackson.core.JsonProcessingException;

import tools.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CustomerIssueKafkaProducer {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerIssueKafkaProducer.class);

    private static final String CUSTOMER_ISSUE_TOPIC =
            "bankflow.customer-issues";

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final ObjectMapper objectMapper;

    public CustomerIssueKafkaProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {

        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishEvent(CustomerIssueEvent event) {

        try {

            String eventMessage = objectMapper.writeValueAsString(event);

            kafkaTemplate.send(
                    CUSTOMER_ISSUE_TOPIC,
                    event.issueId(),
                    eventMessage
            ).whenComplete((result, exception) -> {

                if (exception != null) {

                    logger.error(
                            "Failed to publish customer issue event. IssueId: {}, EventType: {}",
                            event.issueId(),
                            event.eventType(),
                            exception
                    );

                    return;
                }

                logger.info(
                        "Customer issue event published successfully. IssueId: {}, EventType: {}, Partition: {}",
                        event.issueId(),
                        event.eventType(),
                        result.getRecordMetadata().partition()
                );
            });

        } catch (Exception exception) {

            logger.error(
                    "Error publishing customer issue event. IssueId: {}",
                    event.issueId(),
                    exception
            );
        }
    }
}