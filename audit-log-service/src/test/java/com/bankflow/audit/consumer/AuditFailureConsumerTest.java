
package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.producer.AuditFailureReplayProducer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditFailureConsumerTest {

    @Mock
    private AuditFailureReplayProducer replayProducer;

    @InjectMocks
    private AuditFailureConsumer auditFailureConsumer;

    @Test
    void shouldForwardFailedEventToReplayProducer() {

        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("TRANSACTION_CREATED");

        auditFailureConsumer.consumeFailureEvent(event);

        verify(replayProducer).replay(event);
    }

    @Test
    void shouldPropagateReplayProducerException() {

        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID());
        event.setEventType("TRANSACTION_CREATED");

        doThrow(new RuntimeException("Replay failed"))
                .when(replayProducer).replay(event);

        assertThrows(
                RuntimeException.class,
                () -> auditFailureConsumer.consumeFailureEvent(event)
        );
    }
}
