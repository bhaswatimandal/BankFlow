package com.bankflow.audit.producer;

import com.bankflow.audit.dto.AuditEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditFailureReplayProducerTest {

    private static final String AUDIT_TOPIC =
            "bankflow.audit";

    private KafkaTemplate<String, AuditEvent> kafkaTemplate;

    private AuditFailureReplayProducer replayProducer;

    @BeforeEach
    void setUp() {

        kafkaTemplate =
                mock(KafkaTemplate.class);

        replayProducer =
                new AuditFailureReplayProducer(
                        kafkaTemplate,
                        AUDIT_TOPIC);
    }

    @Test
    void shouldPublishReplayEventSuccessfully()
            throws Exception {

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
                .thenReturn(0);

        when(recordMetadata.offset())
                .thenReturn(10L);

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.completedFuture(
                        sendResult);

        when(kafkaTemplate.send(
                any(String.class),
                any(String.class),
                any(AuditEvent.class)))
                .thenReturn(future);

        invokeReplayMethod(auditEvent);

        ArgumentCaptor<String> topicCaptor =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> keyCaptor =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<AuditEvent> eventCaptor =
                ArgumentCaptor.forClass(AuditEvent.class);

        verify(kafkaTemplate)
                .send(
                        topicCaptor.capture(),
                        keyCaptor.capture(),
                        eventCaptor.capture());

        assertEquals(
                AUDIT_TOPIC,
                topicCaptor.getValue());

        assertEquals(
                auditEvent.getEventId().toString(),
                keyCaptor.getValue()
        );

        assertEquals(
                auditEvent,
                eventCaptor.getValue());
    }

    @Test
    void shouldHandleReplayPublishFailure()
            throws Exception {

        UUID transactionId =
                UUID.randomUUID();

        AuditEvent auditEvent =
                createAuditEvent(transactionId);

        RuntimeException kafkaException =
                new RuntimeException(
                        "Kafka replay publish failed");

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.failedFuture(
                        kafkaException);

        when(kafkaTemplate.send(
                any(String.class),
                any(String.class),
                any(AuditEvent.class)))
                .thenReturn(future);

        invokeReplayMethod(auditEvent);

        verify(kafkaTemplate).send(
                AUDIT_TOPIC,
                auditEvent.getEventId().toString(),
                auditEvent
        );
    }

    @Test
    void shouldContainAuditEventReplayMethod() {

        Method replayMethod =
                findReplayMethod();

        assertFalse(
                replayMethod == null,
                "AuditFailureReplayProducer must expose a method accepting AuditEvent");
    }

    private void invokeReplayMethod(
            AuditEvent auditEvent)
            throws Exception {

        Method replayMethod =
                findReplayMethod();

        replayMethod.invoke(
                replayProducer,
                auditEvent);
    }

    private Method findReplayMethod() {

        for (Method method :
                AuditFailureReplayProducer.class
                        .getDeclaredMethods()) {

            if (method.getParameterCount() == 1
                    && AuditEvent.class.isAssignableFrom(
                            method.getParameterTypes()[0])) {

                method.setAccessible(true);
                return method;
            }
        }

        return null;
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