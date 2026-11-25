
package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.service.AuditLogService;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditKafkaConsumerTest {

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuditKafkaConsumer auditKafkaConsumer;

    @Test
    void shouldPassReceivedAuditEventToService() {

        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("TRANSACTION_CREATED");

        ConsumerRecord<String, AuditEvent> record =
                new ConsumerRecord<>(
                        "bankflow.audit",
                        0,
                        10L,
                        event.getEventId().toString(),
                        event
                );

        auditKafkaConsumer.consumeAuditEvent(record);

        verify(auditLogService).saveAuditEvent(event);
    }

    @Test
    void shouldPropagateServiceException() {

        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("TRANSACTION_CREATED");

        ConsumerRecord<String, AuditEvent> record =
                new ConsumerRecord<>(
                        "bankflow.audit",
                        0,
                        11L,
                        event.getEventId().toString(),
                        event
                );

        doThrow(new RuntimeException("Persistence failed"))
                .when(auditLogService).saveAuditEvent(event);

        assertThrows(
                RuntimeException.class,
                () -> auditKafkaConsumer.consumeAuditEvent(record)
        );
    }
}
