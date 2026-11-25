package com.bankflow.audit.producer;

import com.bankflow.audit.dto.AuditEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditKafkaProducerTest {

    private static final String AUDIT_TOPIC =
            "bankflow.audit";

    private KafkaTemplate<String, AuditEvent> kafkaTemplate;

    private AuditKafkaProducer auditKafkaProducer;

    @BeforeEach
    void setUp() {

        kafkaTemplate =
                mock(KafkaTemplate.class);

        auditKafkaProducer =
                new AuditKafkaProducer(
                        kafkaTemplate,
                        AUDIT_TOPIC);
    }

    @Test
    void shouldPublishAuditEventSuccessfully() {

        UUID transactionId =
                UUID.randomUUID();

        AuditEvent auditEvent =
                createAuditEvent(transactionId);

        SendResult<String, AuditEvent> sendResult =
                mock(SendResult.class);

        RecordMetadata recordMetadata =
                mock(RecordMetadata.class);

        when(sendResult.getRecordMetadata())
                .thenReturn(recordMetadata);

        when(recordMetadata.partition())
                .thenReturn(1);

        when(recordMetadata.offset())
                .thenReturn(100L);

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.completedFuture(
                        sendResult);

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                same(auditEvent)))
                .thenReturn(future);

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

        verify(kafkaTemplate).send(
                AUDIT_TOPIC,
                auditEvent.getEventId().toString(),
                auditEvent
        );
    }

    @Test
    void shouldPublishAuditEventWithResourceIdAsMessageKey() {

        UUID transactionId =
                UUID.randomUUID();

        AuditEvent auditEvent =
                createAuditEvent(transactionId);

        SendResult<String, AuditEvent> sendResult =
                mock(SendResult.class);

        when(sendResult.getRecordMetadata())
                .thenReturn(
                        mock(RecordMetadata.class));

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.completedFuture(
                        sendResult);

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                same(auditEvent)))
                .thenReturn(future);

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

        verify(kafkaTemplate).send(
                AUDIT_TOPIC,
                auditEvent.getEventId().toString(),
                auditEvent
        );
    }

    @Test
    void shouldHandleKafkaPublishFailure() {

        UUID transactionId =
                UUID.randomUUID();

        AuditEvent auditEvent =
                createAuditEvent(transactionId);

        RuntimeException kafkaException =
                new RuntimeException(
                        "Kafka publish failed");

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.failedFuture(
                        kafkaException);

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                same(auditEvent)))
                .thenReturn(future);

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

        verify(kafkaTemplate).send(
                AUDIT_TOPIC,
                auditEvent.getEventId().toString(),
                auditEvent
        );
    }

    private AuditEvent createAuditEvent(
            UUID transactionId) {

        AuditEvent auditEvent =
                new AuditEvent();

        auditEvent.setEventId(
                UUID.randomUUID());

        auditEvent.setEventType(
                "TRANSACTION_COMPLETED");

        auditEvent.setResourceId(
                transactionId);

        return auditEvent;
    }
}