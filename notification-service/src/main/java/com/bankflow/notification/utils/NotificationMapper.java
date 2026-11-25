package com.bankflow.notification.utils;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.entity.Notification;

public final class NotificationMapper {

    private NotificationMapper() {
        // Utility class
    }

    public static NotificationResponse toResponse(
            Notification notification) {

        if (notification == null) {
            return null;
        }

        NotificationResponse response =
                new NotificationResponse();

        response.setNotificationId(
                notification.getNotificationId());

        response.setEventId(
                notification.getEventId());

        response.setNotificationType(
                notification.getNotificationType());

        response.setCustomerId(
                notification.getCustomerId());

        response.setTransactionId(
                notification.getTransactionId());

        response.setAmount(
                notification.getAmount());

        response.setCurrency(
                notification.getCurrency());

        response.setTransactionType(
                notification.getTransactionType());

        response.setTransactionStatus(
                notification.getTransactionStatus());

        response.setEventTimestamp(
                notification.getEventTimestamp());

        response.setNotificationStatus(
                notification.getNotificationStatus());

        response.setCreatedAt(
                notification.getCreatedAt());

        response.setReadAt(
                notification.getReadAt());

        return response;
    }
}