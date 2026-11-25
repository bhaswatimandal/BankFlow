package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.CustomerIssueEvent;
import com.bankflow.audit.service.AuditLogService;
import com.bankflow.audit.utils.AuditConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerIssueAuditConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(CustomerIssueAuditConsumer.class);

    private final AuditLogService auditLogService;

    public CustomerIssueAuditConsumer(
            AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @KafkaListener(
            topics = AuditConstants.CUSTOMER_ISSUE_TOPIC,
            groupId = AuditConstants.CUSTOMER_ISSUE_CONSUMER_GROUP,
            containerFactory =
                    "customerIssueKafkaListenerContainerFactory"
    )
    public void consume(CustomerIssueEvent event) {

        log.info(
                "Customer issue audit event received. eventId={}, issueId={}, eventType={}",
                event.getEventId(),
                event.getIssueId(),
                event.getEventType());

        auditLogService.saveCustomerIssueEvent(event);

        log.info(
                "Customer issue audit event processed. eventId={}",
                event.getEventId());
    }
}