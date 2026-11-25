
package com.bankflow.notification.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class NotificationEntityTest {

    @Test
    void shouldSetCreatedAtAndUnreadStatusOnCreate() {
        Notification notification = new Notification();

        notification.onCreate();

        assertNotNull(notification.getCreatedAt());
        assertEquals("UNREAD", notification.getNotificationStatus());
    }

    @Test
    void shouldPreserveExistingCreatedAtAndStatus() {
        Notification notification = new Notification();

        Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");

        notification.setCreatedAt(createdAt);
        notification.setNotificationStatus("READ");

        notification.onCreate();

        assertEquals(createdAt, notification.getCreatedAt());
        assertEquals("READ", notification.getNotificationStatus());
    }

    @Test
    void shouldSetOnlyMissingFieldsOnCreate() {
        Notification notification = new Notification();

        Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");
        notification.setCreatedAt(createdAt);

        notification.onCreate();

        assertEquals(createdAt, notification.getCreatedAt());
        assertEquals("UNREAD", notification.getNotificationStatus());
    }
}
