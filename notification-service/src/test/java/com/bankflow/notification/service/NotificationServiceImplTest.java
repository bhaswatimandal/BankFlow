
package com.bankflow.notification.service;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.entity.Notification;
import com.bankflow.notification.repository.NotificationRepository;
import com.bankflow.notification.security.CustomerAuthorizationService;
import com.bankflow.notification.utils.NotificationConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private CustomerAuthorizationService authorizationService;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private UUID customerId;
    private UUID notificationId;
    private UUID eventId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        notificationId = UUID.randomUUID();
        eventId = UUID.randomUUID();
    }

    private NotificationEvent createNotificationEvent() {
        NotificationEvent event = new NotificationEvent();
        event.setEventId(eventId);
        event.setNotificationType("TRANSACTION_COMPLETED");
        event.setCustomerId(customerId);
        event.setTransactionId(UUID.randomUUID());
        event.setAmount(new BigDecimal("1500.00"));
        event.setCurrency("INR");
        event.setTransactionType("TRANSFER");
        event.setStatus("SUCCESS");
        event.setTimestamp(Instant.now());
        return event;
    }

    private Notification createNotification() {
        Notification notification = new Notification();
        notification.setNotificationId(notificationId);
        notification.setEventId(eventId);
        notification.setNotificationType("TRANSACTION_COMPLETED");
        notification.setCustomerId(customerId);
        notification.setTransactionId(UUID.randomUUID());
        notification.setAmount(new BigDecimal("1500.00"));
        notification.setCurrency("INR");
        notification.setTransactionType("TRANSFER");
        notification.setTransactionStatus("SUCCESS");
        notification.setEventTimestamp(Instant.now());
        notification.setNotificationStatus(NotificationConstants.STATUS_UNREAD);
        notification.setCreatedAt(Instant.now());
        return notification;
    }

    private CustomerIssueEvent createCustomerIssueEvent() {
        CustomerIssueEvent event = new CustomerIssueEvent();
        event.setEventId(eventId);
        event.setIssueId(UUID.randomUUID());
        event.setCustomerId(customerId);
        event.setEventType("ISSUE_CREATED");
        event.setStatus("OPEN");
        event.setOccurredAt(Instant.now());
        return event;
    }

    @Test
    void shouldProcessNotificationEventSuccessfully() {
        NotificationEvent event = createNotificationEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        notificationService.processNotificationEvent(event);

        verify(notificationRepository).save(any(Notification.class));

        verify(notificationRepository).findByEventId(eventId);
    }

    @Test
    void shouldRejectNullNotificationEvent() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processNotificationEvent(null));

        assertEquals(
                NotificationConstants.INVALID_EVENT_MESSAGE,
                exception.getMessage());

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectNotificationEventWithoutEventId() {
        NotificationEvent event = createNotificationEvent();
        event.setEventId(null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.processNotificationEvent(event));

        assertEquals(
                NotificationConstants.EVENT_ID_REQUIRED_MESSAGE,
                exception.getMessage());

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldIgnoreDuplicateNotificationEvent() {
        NotificationEvent event = createNotificationEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.of(createNotification()));

        notificationService.processNotificationEvent(event);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreConcurrentDuplicateNotificationEvent() {
        NotificationEvent event = createNotificationEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(createNotification()));

        doThrow(new DataIntegrityViolationException("Duplicate event"))
                .when(notificationRepository).save(any(Notification.class));

        assertDoesNotThrow(
                () -> notificationService.processNotificationEvent(event));

        verify(notificationRepository, times(2)).findByEventId(eventId);
    }

    @Test
    void shouldRethrowIntegrityViolationWhenEventIsNotDuplicate() {
        NotificationEvent event = createNotificationEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        doThrow(new DataIntegrityViolationException("Database failure"))
                .when(notificationRepository).save(any(Notification.class));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> notificationService.processNotificationEvent(event));

        verify(notificationRepository, times(2)).findByEventId(eventId);
    }

    @Test
    void shouldReturnCustomerNotifications() {
        Notification notification = createNotification();

        Page<Notification> notificationPage =
                new PageImpl<>(List.of(notification));

        when(notificationRepository.findByCustomerId(
                eq(customerId), any(Pageable.class)))
                .thenReturn(notificationPage);

        Page<NotificationResponse> result =
                notificationService.getCustomerNotifications(customerId, 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals(notificationId,
                result.getContent().get(0).getNotificationId());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationRepository).findByCustomerId(
                eq(customerId), any(Pageable.class));
    }

    @Test
    void shouldReturnUnreadNotifications() {
        Notification notification = createNotification();

        when(notificationRepository.findByCustomerIdAndNotificationStatus(
                eq(customerId),
                eq(NotificationConstants.STATUS_UNREAD),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification)));

        Page<NotificationResponse> result =
                notificationService.getUnreadNotifications(customerId, 0, 10);

        assertEquals(1, result.getTotalElements());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationRepository).findByCustomerIdAndNotificationStatus(
                eq(customerId),
                eq(NotificationConstants.STATUS_UNREAD),
                any(Pageable.class));
    }

    @Test
    void shouldRejectNullCustomerIdForCustomerNotifications() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.getCustomerNotifications(null, 0, 10));

        verify(authorizationService).validateCustomerOwnership(null);
        verifyNoMoreInteractions(notificationRepository);
    }

    @Test
    void shouldRejectNegativePageNumber() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.getCustomerNotifications(customerId, -1, 10));

        verify(authorizationService).validateCustomerOwnership(customerId);
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectZeroPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.getCustomerNotifications(customerId, 0, 0));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectNegativePageForUnreadNotifications() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.getUnreadNotifications(customerId, -1, 10));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectNullCustomerIdForUnreadNotifications() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.getUnreadNotifications(null, 0, 10));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldMarkNotificationAsRead() {
        Notification notification = createNotification();

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response =
                notificationService.markAsRead(customerId, notificationId);

        assertEquals(NotificationConstants.STATUS_READ,
                notification.getNotificationStatus());

        assertNotNull(notification.getReadAt());
        assertEquals(notificationId, response.getNotificationId());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationRepository).save(notification);
    }

    @Test
    void shouldNotSaveNotificationWhenAlreadyRead() {
        Notification notification = createNotification();
        notification.setNotificationStatus(NotificationConstants.STATUS_READ);
        notification.setReadAt(Instant.now());

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));

        NotificationResponse response =
                notificationService.markAsRead(customerId, notificationId);

        assertEquals(NotificationConstants.STATUS_READ,
                response.getNotificationStatus());

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldRejectNullNotificationId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.markAsRead(customerId, null));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldRejectNotificationThatDoesNotExist() {
        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.markAsRead(customerId, notificationId));
    }

    @Test
    void shouldRejectNotificationBelongingToAnotherCustomer() {
        Notification notification = createNotification();
        notification.setCustomerId(UUID.randomUUID());

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.markAsRead(customerId, notificationId));

        assertEquals(
                NotificationConstants.NOTIFICATION_NOT_FOUND_MESSAGE,
                exception.getMessage());

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldProcessCustomerIssueEventSuccessfully() {
        CustomerIssueEvent event = createCustomerIssueEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        notificationService.processCustomerIssueEvent(event);

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void shouldIgnoreNullCustomerIssueEvent() {
        assertDoesNotThrow(
                () -> notificationService.processCustomerIssueEvent(null));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldIgnoreCustomerIssueEventWithMissingRequiredFields() {
        CustomerIssueEvent event = createCustomerIssueEvent();
        event.setCustomerId(null);

        assertDoesNotThrow(
                () -> notificationService.processCustomerIssueEvent(event));

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldIgnoreDuplicateCustomerIssueEvent() {
        CustomerIssueEvent event = createCustomerIssueEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.of(createNotification()));

        notificationService.processCustomerIssueEvent(event);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreConcurrentDuplicateCustomerIssueEvent() {
        CustomerIssueEvent event = createCustomerIssueEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(createNotification()));

        doThrow(new DataIntegrityViolationException("Duplicate event"))
                .when(notificationRepository).save(any(Notification.class));

        assertDoesNotThrow(
                () -> notificationService.processCustomerIssueEvent(event));

        verify(notificationRepository, times(2)).findByEventId(eventId);
    }

    @Test
    void shouldRethrowCustomerIssuePersistenceFailure() {
        CustomerIssueEvent event = createCustomerIssueEvent();

        when(notificationRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        doThrow(new DataIntegrityViolationException("Database failure"))
                .when(notificationRepository).save(any(Notification.class));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> notificationService.processCustomerIssueEvent(event));
    }

    @Test
    void shouldUseCorrectPaginationAndSorting() {
        when(notificationRepository.findByCustomerId(
                eq(customerId), any(Pageable.class)))
                .thenReturn(Page.empty());

        notificationService.getCustomerNotifications(customerId, 2, 20);

        var captor = org.mockito.ArgumentCaptor.forClass(Pageable.class);

        verify(notificationRepository).findByCustomerId(
                eq(customerId), captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(PageRequest.of(
                2,
                20,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC,
                        NotificationConstants.CREATED_AT_SORT_FIELD)),
                pageable);
    }
}
