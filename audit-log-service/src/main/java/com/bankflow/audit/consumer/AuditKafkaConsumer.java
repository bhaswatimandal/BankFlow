package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.service.AuditLogService;
import com.bankflow.audit.utils.AuditConstants;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditKafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(AuditKafkaConsumer.class);

    private final AuditLogService auditLogService;

    public AuditKafkaConsumer(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @KafkaListener(
            topics = "${kafka.topic.audit}",
            groupId = AuditConstants.AUDIT_CONSUMER_GROUP,
            containerFactory = "kafkaListenerContainerFactory")
    public void consumeAuditEvent(
            ConsumerRecord<String, AuditEvent> record) {

        AuditEvent auditEvent = record.value();

        log.info(
                "Audit event received. eventId={}, eventType={}, partition={}, offset={}",
                auditEvent.getEventId(),
                auditEvent.getEventType(),
                record.partition(),
                record.offset());

        auditLogService.saveAuditEvent(auditEvent);

        log.info(
                "Audit event processed successfully. eventId={}",
                auditEvent.getEventId());
    }
}