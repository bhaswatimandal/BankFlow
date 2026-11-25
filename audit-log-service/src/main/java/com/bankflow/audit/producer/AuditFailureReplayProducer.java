package com.bankflow.audit.producer;

import com.bankflow.audit.dto.AuditEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class AuditFailureReplayProducer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    AuditFailureReplayProducer.class);

    private final KafkaTemplate<String, AuditEvent> kafkaTemplate;
    private final String auditTopic;

    public AuditFailureReplayProducer(
            KafkaTemplate<String, AuditEvent> kafkaTemplate,
            @Value("${kafka.topic.audit}")
            String auditTopic) {

        this.kafkaTemplate = kafkaTemplate;
        this.auditTopic = auditTopic;
    }

    public void replay(AuditEvent auditEvent) {

        String messageKey =
                auditEvent.getEventId().toString();

        log.info(
                "Replaying failed audit event: eventId={}, eventType={}",
                auditEvent.getEventId(),
                auditEvent.getEventType());

        kafkaTemplate
                .send(
                        auditTopic,
                        messageKey,
                        auditEvent)
                .whenComplete((result, exception) -> {

                    if (exception != null) {

                        log.error(
                                "Failed to replay audit event: eventId={}",
                                auditEvent.getEventId(),
                                exception);

                        return;
                    }

                    log.info(
                            "Audit event replayed successfully: eventId={}, partition={}, offset={}",
                            auditEvent.getEventId(),
                            result.getRecordMetadata()
                                    .partition(),
                            result.getRecordMetadata()
                                    .offset());
                });
    }
}