package com.bankflow.transaction.producer;

import com.bankflow.transaction.dto.AuditEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditKafkaProducerTest {

    @Mock
    private KafkaTemplate<String, AuditEvent> kafkaTemplate;

    private AuditKafkaProducer auditKafkaProducer;

    private static final String AUDIT_TOPIC =
            "bankflow.audit";

    @BeforeEach
    void setUp() {

        MockitoAnnotations.openMocks(this);

        auditKafkaProducer =
                new AuditKafkaProducer(
                        kafkaTemplate,
                        AUDIT_TOPIC);
    }

    @Test
    void shouldPublishAuditEventSuccessfully() {

        UUID eventId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        AuditEvent auditEvent =
                new AuditEvent();

        auditEvent.setEventId(eventId);
        auditEvent.setEventType(
                "TRANSACTION_COMPLETED");
        auditEvent.setResourceId(transactionId);

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.completedFuture(null);

        when(kafkaTemplate.send(
                eq(AUDIT_TOPIC),
                eq(transactionId.toString()),
                same(auditEvent)))
                .thenReturn(future);

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

        verify(kafkaTemplate)
                .send(
                        eq(AUDIT_TOPIC),
                        eq(transactionId.toString()),
                        same(auditEvent));
    }

    @Test
    void shouldUseResourceIdAsMessageKey() {

        UUID transactionId = UUID.randomUUID();

        AuditEvent auditEvent =
                new AuditEvent();

        auditEvent.setEventId(
                UUID.randomUUID());

        auditEvent.setResourceId(
                transactionId);

        CompletableFuture<SendResult<String, AuditEvent>>
                future =
                CompletableFuture.completedFuture(null);

        when(kafkaTemplate.send(
                any(String.class),
                any(String.class),
                any(AuditEvent.class)))
                .thenReturn(future);

        auditKafkaProducer.publishAuditEvent(
                auditEvent);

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
                transactionId.toString(),
                keyCaptor.getValue());

        assertSame(
                auditEvent,
                eventCaptor.getValue());
    }
}