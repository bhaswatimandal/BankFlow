package com.bankflow.notification.service;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.dto.NotificationResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface NotificationService {

    void processNotificationEvent(
            NotificationEvent notificationEvent);

    Page<NotificationResponse> getCustomerNotifications(
            UUID customerId,
            int page,
            int size);

    Page<NotificationResponse> getUnreadNotifications(
            UUID customerId,
            int page,
            int size);

    NotificationResponse markAsRead(
            UUID customerId,
            UUID notificationId);

	void processCustomerIssueEvent(CustomerIssueEvent event);
}