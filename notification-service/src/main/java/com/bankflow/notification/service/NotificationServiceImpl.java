package com.bankflow.notification.service;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.entity.Notification;
import com.bankflow.notification.repository.NotificationRepository;
import com.bankflow.notification.security.CustomerAuthorizationService;
import com.bankflow.notification.utils.NotificationConstants;
import com.bankflow.notification.utils.NotificationMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationServiceImpl
        implements NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationServiceImpl.class);


    private final NotificationRepository notificationRepository;
    private final CustomerAuthorizationService customerAuthorizationService;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            CustomerAuthorizationService customerAuthorizationService) {

        this.notificationRepository = notificationRepository;
        this.customerAuthorizationService = customerAuthorizationService;
    }

    @Override
    @Transactional
    public void processNotificationEvent(
            NotificationEvent notificationEvent) {

        if (notificationEvent == null) {
            throw new IllegalArgumentException(
                    NotificationConstants.INVALID_EVENT_MESSAGE);
        }

        if (notificationEvent.getEventId() == null) {
            throw new IllegalArgumentException(
                    NotificationConstants.EVENT_ID_REQUIRED_MESSAGE);
        }

        log.info(
                "Processing notification event. eventId={}, notificationType={}, customerId={}",
                notificationEvent.getEventId(),
                notificationEvent.getNotificationType(),
                notificationEvent.getCustomerId());

        /*
         * Idempotency check.
         *
         * Kafka may deliver the same event more than once.
         * We must not create duplicate notifications.
         */
        if (notificationRepository
                .findByEventId(notificationEvent.getEventId())
                .isPresent()) {

            log.info(
                    "Notification event already processed. eventId={}",
                    notificationEvent.getEventId());

            return;
        }

        Notification notification =
                mapToNotification(notificationEvent);

        try {

            notificationRepository.save(notification);

            log.info(
                    "Notification persisted successfully. eventId={}, notificationId={}",
                    notificationEvent.getEventId(),
                    notification.getNotificationId());

        } catch (DataIntegrityViolationException exception) {

            /*
             * Protects against two consumers processing the same
             * event at nearly the same time.
             */
            if (notificationRepository
                    .findByEventId(notificationEvent.getEventId())
                    .isPresent()) {

                log.info(
                        "Duplicate notification event detected during persistence. eventId={}",
                        notificationEvent.getEventId());

                return;
            }

            log.error(
                    "Failed to persist notification. eventId={}",
                    notificationEvent.getEventId(),
                    exception);

            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getCustomerNotifications(
            UUID customerId,
            int page,
            int size) {

        customerAuthorizationService.validateCustomerOwnership(customerId);

        validateCustomerId(customerId);
        validatePagination(page, size);

        Pageable pageable = createPageable(page, size);

        log.debug(
                "Fetching customer notifications. customerId={}, page={}, size={}",
                customerId,
                page,
                size);

        return notificationRepository
                .findByCustomerId(customerId, pageable)
                .map(NotificationMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getUnreadNotifications(
            UUID customerId,
            int page,
            int size) {

        customerAuthorizationService.validateCustomerOwnership(customerId);

        validateCustomerId(customerId);
        validatePagination(page, size);

        Pageable pageable = createPageable(page, size);

        log.debug(
                "Fetching unread notifications. customerId={}, page={}, size={}",
                customerId,
                page,
                size);

        return notificationRepository
                .findByCustomerIdAndNotificationStatus(
                        customerId,
                        NotificationConstants.STATUS_UNREAD,
                        pageable)
                .map(NotificationMapper::toResponse);
    }
    @Override
    @Transactional
    public NotificationResponse markAsRead(
            UUID customerId,
            UUID notificationId) {

    	 customerAuthorizationService.validateCustomerOwnership(customerId);

        validateCustomerId(customerId);
        

        if (notificationId == null) {
            throw new IllegalArgumentException(
            		NotificationConstants.NOTIFICATION_ID_REQUIRED_MESSAGE);
        }

        log.info(
                "Marking notification as read. customerId={}, notificationId={}",
                customerId,
                notificationId);

        Notification notification =
                notificationRepository
                        .findById(notificationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Notification not found"));

        /*
         * Ownership check.
         *
         * A customer must only be able to update
         * their own notification.
         */
        if (!customerId.equals(
                notification.getCustomerId())) {

            throw new IllegalArgumentException(
            		NotificationConstants.NOTIFICATION_NOT_FOUND_MESSAGE);
        }

        /*
         * Idempotent operation.
         *
         * Calling the API again for an already-read
         * notification should not cause an error.
         */
        if (!NotificationConstants.STATUS_READ.equals(
                notification.getNotificationStatus())) {

            notification.setNotificationStatus(
                    NotificationConstants.STATUS_READ);

            notification.setReadAt(
                    Instant.now());

            notification =
                    notificationRepository.save(notification);

            log.info(
                    "Notification marked as read. notificationId={}",
                    notificationId);
        }

        return NotificationMapper.toResponse(
                notification);
    }

    private Notification mapToNotification(
            NotificationEvent event) {

        Notification notification =
                new Notification();

        notification.setEventId(
                event.getEventId());

        notification.setNotificationType(
                event.getNotificationType());

        notification.setCustomerId(
                event.getCustomerId());

        notification.setTransactionId(
                event.getTransactionId());

        notification.setAmount(
                event.getAmount());

        notification.setCurrency(
                event.getCurrency());

        notification.setTransactionType(
                event.getTransactionType());

        notification.setTransactionStatus(
                event.getStatus());

        notification.setEventTimestamp(
                event.getTimestamp());

        notification.setNotificationStatus(
                NotificationConstants.STATUS_UNREAD);

        return notification;
    }

    private Pageable createPageable(
            int page,
            int size) {

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        NotificationConstants.CREATED_AT_SORT_FIELD));
    }

    private void validateCustomerId(
            UUID customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
            		NotificationConstants.CUSTOMER_ID_REQUIRED_MESSAGE);
        }
    }

    private void validatePagination(
            int page,
            int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
            		NotificationConstants.INVALID_PAGE_MESSAGE);
        }

        if (size <= 0) {
            throw new IllegalArgumentException(
            		NotificationConstants.INVALID_PAGE_SIZE_MESSAGE);
        }
    }
    
    @Override
    @Transactional
    public void processCustomerIssueEvent(CustomerIssueEvent event) {

        try {
            if (event == null
                    || event.getEventId() == null
                    || event.getIssueId() == null
                    || event.getCustomerId() == null
                    || event.getEventType() == null
                    || event.getOccurredAt() == null) {

                log.warn("Invalid customer issue event received");
                return;
            }

            // Idempotency check
            if (notificationRepository.findByEventId(event.getEventId()).isPresent()) {
                log.info("Customer issue event already processed. EventId: {}",
                        event.getEventId());
                return;
            }

            Notification notification = new Notification();

            notification.setEventId(event.getEventId());
            notification.setNotificationType(event.getEventType());
            notification.setCustomerId(event.getCustomerId());
            notification.setIssueId(event.getIssueId());
            notification.setTransactionStatus(event.getStatus());
            notification.setEventTimestamp(event.getOccurredAt());
            notification.setNotificationStatus("UNREAD");

            notificationRepository.save(notification);

            log.info("Customer issue notification saved successfully. EventId: {}, IssueId: {}",
                    event.getEventId(), event.getIssueId());

        } catch (DataIntegrityViolationException exception) {

            if (notificationRepository.findByEventId(event.getEventId()).isPresent()) {
                log.info("Duplicate customer issue event ignored. EventId: {}",
                        event.getEventId());
                return;
            }

            log.error("Failed to save customer issue notification. EventId: {}",
                    event.getEventId(), exception);
            throw exception;

        } catch (Exception exception) {
            log.error("Error processing customer issue event. EventId: {}",
                    event != null ? event.getEventId() : null, exception);
            throw exception;
        }
    }
}