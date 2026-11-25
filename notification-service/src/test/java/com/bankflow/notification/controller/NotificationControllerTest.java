
package com.bankflow.notification.controller;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.security.CustomerAuthorizationService;
import com.bankflow.notification.service.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private CustomerAuthorizationService authorizationService;

    @InjectMocks
    private NotificationController notificationController;

    private UUID customerId;
    private UUID notificationId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        notificationId = UUID.randomUUID();
    }

    @Test
    void shouldGetCustomerNotifications() {
        Page<NotificationResponse> page = Page.empty();

        when(notificationService.getCustomerNotifications(customerId, 0, 10))
                .thenReturn(page);

        ResponseEntity<Page<NotificationResponse>> response =
                notificationController.getCustomerNotifications(
                        customerId, 0, 10);

        assertEquals(200, response.getStatusCode().value());
        assertSame(page, response.getBody());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationService).getCustomerNotifications(customerId, 0, 10);
    }

    @Test
    void shouldGetUnreadNotifications() {
        Page<NotificationResponse> page = Page.empty();

        when(notificationService.getUnreadNotifications(customerId, 0, 10))
                .thenReturn(page);

        ResponseEntity<Page<NotificationResponse>> response =
                notificationController.getUnreadNotifications(
                        customerId, 0, 10);

        assertEquals(200, response.getStatusCode().value());
        assertSame(page, response.getBody());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationService).getUnreadNotifications(customerId, 0, 10);
    }

    @Test
    void shouldMarkNotificationAsRead() {
        NotificationResponse notificationResponse = new NotificationResponse();
        notificationResponse.setNotificationId(notificationId);

        when(notificationService.markAsRead(customerId, notificationId))
                .thenReturn(notificationResponse);

        ResponseEntity<NotificationResponse> response =
                notificationController.markAsRead(customerId, notificationId);

        assertEquals(200, response.getStatusCode().value());
        assertSame(notificationResponse, response.getBody());

        verify(authorizationService).validateCustomerOwnership(customerId);
        verify(notificationService).markAsRead(customerId, notificationId);
    }

    @Test
    void shouldNotCallServiceWhenAuthorizationFails() {
        doThrow(new org.springframework.security.access.AccessDeniedException(
                "Not authorized"))
                .when(authorizationService)
                .validateCustomerOwnership(customerId);

        assertThrows(
                org.springframework.security.access.AccessDeniedException.class,
                () -> notificationController.getCustomerNotifications(
                        customerId, 0, 10));

        verifyNoInteractions(notificationService);
    }
}
