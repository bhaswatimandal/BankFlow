
package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.service.NotificationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerIssueKafkaConsumerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CustomerIssueKafkaConsumer consumer;

    @Test
    void shouldDelegateCustomerIssueEventToService() {
        CustomerIssueEvent event = createEvent();

        consumer.consume(event);

        verify(notificationService).processCustomerIssueEvent(event);
    }

    @Test
    void shouldPropagateServiceException() {
        CustomerIssueEvent event = createEvent();

        doThrow(new RuntimeException("Processing failed"))
                .when(notificationService)
                .processCustomerIssueEvent(event);

        assertThrows(
                RuntimeException.class,
                () -> consumer.consume(event));
    }

    private CustomerIssueEvent createEvent() {
        CustomerIssueEvent event = new CustomerIssueEvent();
        event.setEventId(UUID.randomUUID());
        event.setIssueId(UUID.randomUUID());
        event.setCustomerId(UUID.randomUUID());
        event.setEventType("ISSUE_CREATED");
        event.setStatus("OPEN");
        event.setOccurredAt(Instant.now());
        return event;
    }
}
