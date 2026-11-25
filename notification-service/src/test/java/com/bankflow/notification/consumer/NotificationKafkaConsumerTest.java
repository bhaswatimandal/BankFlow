
package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.NotificationEvent;
import com.bankflow.notification.service.NotificationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationKafkaConsumerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationKafkaConsumer consumer;

    @Test
    void shouldDelegateNotificationEventToService() {
        NotificationEvent event = new NotificationEvent();
        event.setEventId(UUID.randomUUID());
        event.setNotificationType("TRANSACTION_COMPLETED");
        event.setCustomerId(UUID.randomUUID());

        consumer.consume(event);

        verify(notificationService).processNotificationEvent(event);
    }

    @Test
    void shouldPropagateServiceException() {
        NotificationEvent event = new NotificationEvent();
        event.setEventId(UUID.randomUUID());
        event.setNotificationType("TRANSACTION_COMPLETED");
        event.setCustomerId(UUID.randomUUID());

        doThrow(new RuntimeException("Processing failed"))
                .when(notificationService)
                .processNotificationEvent(event);

        assertThrows(
                RuntimeException.class,
                () -> consumer.consume(event));
    }
}
