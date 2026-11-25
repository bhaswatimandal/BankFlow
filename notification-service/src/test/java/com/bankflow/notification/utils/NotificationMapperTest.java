
package com.bankflow.notification.utils;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.entity.Notification;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NotificationMapperTest {

    @Test
    void shouldMapNotificationEntityToResponse() {
        Notification notification = new Notification();

        UUID notificationId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();

        Instant eventTimestamp = Instant.now();
        Instant createdAt = Instant.now();
        Instant readAt = Instant.now();

        notification.setNotificationId(notificationId);
        notification.setEventId(eventId);
        notification.setNotificationType("TRANSACTION_COMPLETED");
        notification.setCustomerId(customerId);
        notification.setTransactionId(transactionId);
        notification.setAmount(new BigDecimal("1200.50"));
        notification.setCurrency("INR");
        notification.setTransactionType("TRANSFER");
        notification.setTransactionStatus("SUCCESS");
        notification.setEventTimestamp(eventTimestamp);
        notification.setNotificationStatus("READ");
        notification.setCreatedAt(createdAt);
        notification.setReadAt(readAt);

        NotificationResponse response =
                NotificationMapper.toResponse(notification);

        assertNotNull(response);
        assertEquals(notificationId, response.getNotificationId());
        assertEquals(eventId, response.getEventId());
        assertEquals("TRANSACTION_COMPLETED", response.getNotificationType());
        assertEquals(customerId, response.getCustomerId());
        assertEquals(transactionId, response.getTransactionId());
        assertEquals(new BigDecimal("1200.50"), response.getAmount());
        assertEquals("INR", response.getCurrency());
        assertEquals("TRANSFER", response.getTransactionType());
        assertEquals("SUCCESS", response.getTransactionStatus());
        assertEquals(eventTimestamp, response.getEventTimestamp());
        assertEquals("READ", response.getNotificationStatus());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(readAt, response.getReadAt());
    }

    @Test
    void shouldReturnNullWhenEntityIsNull() {
        assertNull(NotificationMapper.toResponse(null));
    }
}
