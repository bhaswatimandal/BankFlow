package com.bankflow.transaction.producer;

import com.bankflow.transaction.dto.AuditEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class AuditKafkaProducer {

    private static final Logger log =
            LoggerFactory.getLogger(AuditKafkaProducer.class);

    private final KafkaTemplate<String, AuditEvent> kafkaTemplate;
    private final String auditTopic;

    public AuditKafkaProducer(
            KafkaTemplate<String, AuditEvent> kafkaTemplate,
            @Value("${kafka.topic.audit}") String auditTopic) {

        this.kafkaTemplate = kafkaTemplate;
        this.auditTopic = auditTopic;
    }

    public void publishAuditEvent(AuditEvent auditEvent) {

        String messageKey =
                auditEvent.getResourceId().toString();

        log.info(
                "Publishing audit event. eventId={}, eventType={}, resourceId={}",
                auditEvent.getEventId(),
                auditEvent.getEventType(),
                auditEvent.getResourceId());

        kafkaTemplate
                .send(auditTopic, messageKey, auditEvent)
                .whenComplete((result, exception) -> {

                    if (exception != null) {
                        log.error(
                                "Failed to publish audit event. eventId={}, eventType={}",
                                auditEvent.getEventId(),
                                auditEvent.getEventType(),
                                exception);
                        return;
                    }

                    log.info(
                            "Audit event published successfully. eventId={}, partition={}, offset={}",
                            auditEvent.getEventId(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                });
    }
}