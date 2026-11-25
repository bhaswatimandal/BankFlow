package com.bankflow.customerissue.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerIssueEvent(

        UUID eventId,

        String issueId,

        String customerId,

        String eventType,

        String status,

        Instant occurredAt

) {
}