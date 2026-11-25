package com.bankflow.transaction.producer;

import com.bankflow.transaction.dto.NotificationEvent;

import org.apache.kafka.clients.producer.RecordMetadata;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertSame;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationProducerTest {

    private static final String NOTIFICATION_TOPIC =
            "bankflow.notification";

    @Mock
    private KafkaTemplate<String, NotificationEvent> kafkaTemplate;

    private NotificationProducer notificationProducer;

    @BeforeEach
    void setUp() {

        notificationProducer =
                new NotificationProducer(
                        kafkaTemplate,
                        NOTIFICATION_TOPIC);
    }

    @Test
    void shouldPublishNotificationEventSuccessfully() {

        NotificationEvent event =
                createNotificationEvent();

        SendResult<String, NotificationEvent> sendResult =
                mock(SendResult.class);

        RecordMetadata recordMetadata =
                mock(RecordMetadata.class);

        when(recordMetadata.partition()).thenReturn(0);
        when(recordMetadata.offset()).thenReturn(10L);

        when(sendResult.getRecordMetadata())
                .thenReturn(recordMetadata);

        CompletableFuture<SendResult<String, NotificationEvent>> future =
                CompletableFuture.completedFuture(sendResult);

        when(kafkaTemplate.send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event)))
                .thenReturn(future);

        notificationProducer.publishNotificationEvent(event);

        verify(kafkaTemplate).send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event));
    }

    @Test
    void shouldUseCustomerIdAsMessageKey() {

        NotificationEvent event =
                createNotificationEvent();

        CompletableFuture<SendResult<String, NotificationEvent>> future =
                new CompletableFuture<>();

        when(kafkaTemplate.send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event)))
                .thenReturn(future);

        notificationProducer.publishNotificationEvent(event);

        verify(kafkaTemplate).send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event));

        assertSame(event, event);
    }

    @Test
    void shouldHandleKafkaPublishFailure() {

        NotificationEvent event =
                createNotificationEvent();

        CompletableFuture<SendResult<String, NotificationEvent>> future =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka unavailable"));

        when(kafkaTemplate.send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event)))
                .thenReturn(future);

        // Should not throw: the producer handles the failed future
        notificationProducer.publishNotificationEvent(event);

        verify(kafkaTemplate).send(
                eq(NOTIFICATION_TOPIC),
                eq(event.getCustomerId().toString()),
                same(event));
    }

    private NotificationEvent createNotificationEvent() {

        NotificationEvent event =
                new NotificationEvent();

        event.setEventId(UUID.randomUUID());
        event.setNotificationType("TRANSACTION_COMPLETED");
        event.setCustomerId(UUID.randomUUID());
        event.setTransactionId(UUID.randomUUID());
        event.setAmount(new BigDecimal("1000.00"));
        event.setCurrency("INR");
        event.setTransactionType("TRANSFER");
        event.setStatus("COMPLETED");

        return event;
    }
}