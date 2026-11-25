
package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.CustomerIssueEvent;
import com.bankflow.audit.service.AuditLogService;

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
class CustomerIssueAuditConsumerTest {

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private CustomerIssueAuditConsumer customerIssueAuditConsumer;

    @Test
    void shouldPassCustomerIssueEventToService() {

        CustomerIssueEvent event = createEvent();

        customerIssueAuditConsumer.consume(event);

        verify(auditLogService).saveCustomerIssueEvent(event);
    }

    @Test
    void shouldPropagateServiceException() {

        CustomerIssueEvent event = createEvent();

        doThrow(new IllegalArgumentException("Invalid event"))
                .when(auditLogService).saveCustomerIssueEvent(event);

        assertThrows(
                IllegalArgumentException.class,
                () -> customerIssueAuditConsumer.consume(event)
        );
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
