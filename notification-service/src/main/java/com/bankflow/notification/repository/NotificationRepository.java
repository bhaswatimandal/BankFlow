package com.bankflow.notification.repository;

import com.bankflow.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByEventId(UUID eventId);

    Page<Notification> findByCustomerId(
            UUID customerId,
            Pageable pageable);

    Page<Notification> findByCustomerIdAndNotificationStatus(
            UUID customerId,
            String notificationStatus,
            Pageable pageable);
}