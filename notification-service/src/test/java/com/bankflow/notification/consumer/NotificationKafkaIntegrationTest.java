package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.entity.Notification;
import com.bankflow.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
        partitions = 1,
        topics = {"bankflow.notification"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class NotificationKafkaIntegrationTest {

    private static final String TOPIC =
            "bankflow.notification";

    @Autowired
    private KafkaTemplate<String, NotificationEvent>
            kafkaTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
    }

    @Test
    void shouldConsumeNotificationEventAndPersistIt()
            throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        NotificationEvent event =
                createNotificationEvent(
                        eventId,
                        customerId,
                        transactionId);

        kafkaTemplate
                .send(
                        TOPIC,
                        customerId.toString(),
                        event)
                .get();

        Optional<Notification> notification =
                waitForNotification(eventId);

        assertTrue(
                notification.isPresent(),
                "Notification should be persisted");

        assertEquals(
                eventId,
                notification.get().getEventId());

        assertEquals(
                customerId,
                notification.get().getCustomerId());

        assertEquals(
                transactionId,
                notification.get().getTransactionId());

        assertEquals(
                "TRANSACTION_DEBITED",
                notification.get().getNotificationType());

        assertEquals(
                "INR",
                notification.get().getCurrency());

        assertEquals(
                new BigDecimal("1000.00"),
                notification.get().getAmount());

        assertEquals(
                "UNREAD",
                notification.get().getNotificationStatus());
    }

    @Test
    void shouldNotCreateDuplicateNotification()
            throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        NotificationEvent event =
                createNotificationEvent(
                        eventId,
                        customerId,
                        transactionId);

        kafkaTemplate
                .send(
                        TOPIC,
                        customerId.toString(),
                        event)
                .get();

        waitForNotification(eventId);

        /*
         * Send the exact same event again.
         */
        kafkaTemplate
                .send(
                        TOPIC,
                        customerId.toString(),
                        event)
                .get();

        waitUntilNotificationCount(eventId, 1);

        long count =
                notificationRepository
                        .findAll()
                        .stream()
                        .filter(notification ->
                                eventId.equals(
                                        notification.getEventId()))
                        .count();

        assertEquals(
                1,
                count,
                "Duplicate Kafka event must not create another notification");
    }

    private NotificationEvent createNotificationEvent(
            UUID eventId,
            UUID customerId,
            UUID transactionId) {

        NotificationEvent event =
                new NotificationEvent();

        event.setEventId(eventId);

        event.setNotificationType(
                "TRANSACTION_DEBITED");

        event.setCustomerId(
                customerId);

        event.setTransactionId(
                transactionId);

        event.setAmount(
                new BigDecimal("1000.00"));

        event.setCurrency("INR");

        event.setTransactionType(
                "TRANSFER");

        event.setStatus("COMPLETED");

        event.setTimestamp(
                Instant.now());

        return event;
    }

    private Optional<Notification> waitForNotification(
            UUID eventId)
            throws InterruptedException {

        long timeoutMillis = 10_000L;
        long pollingIntervalMillis = 200L;

        long startTime =
                System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime
                < timeoutMillis) {

            Optional<Notification> notification =
                    notificationRepository
                            .findByEventId(eventId);

            if (notification.isPresent()) {
                return notification;
            }

            Thread.sleep(pollingIntervalMillis);
        }

        return Optional.empty();
    }

    private void waitUntilNotificationCount(
            UUID eventId,
            long expectedCount)
            throws InterruptedException {

        long timeoutMillis = 10_000L;
        long pollingIntervalMillis = 200L;

        long startTime =
                System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime
                < timeoutMillis) {

            long count =
                    notificationRepository
                            .findAll()
                            .stream()
                            .filter(notification ->
                                    eventId.equals(
                                            notification.getEventId()))
                            .count();

            if (count == expectedCount) {
                return;
            }

            Thread.sleep(pollingIntervalMillis);
        }
    }
}