package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.producer.AuditFailureReplayProducer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditFailureConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    AuditFailureConsumer.class);

    private final AuditFailureReplayProducer replayProducer;

    public AuditFailureConsumer(
            AuditFailureReplayProducer replayProducer) {

        this.replayProducer = replayProducer;
    }

    @KafkaListener(
            topics = "${kafka.topic.audit.failure}",
            groupId = "audit-failure-replay-group",
            containerFactory =
                    "failureReplayKafkaListenerContainerFactory",
            autoStartup =
                    "${kafka.replay.enabled:false}")
    public void consumeFailureEvent(
            AuditEvent auditEvent) {

        log.info(
                "Failed audit event received for replay: eventId={}, eventType={}",
                auditEvent.getEventId(),
                auditEvent.getEventType());

        replayProducer.replay(
                auditEvent);
    }
}