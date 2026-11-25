package com.bankflow.audit.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID auditId,
        UUID eventId,
        String eventType,
        String serviceName,
        String action,
        String resourceType,
        UUID resourceId,
        UUID actorId,
        String actorType,
        String outcome,
        Instant eventTimestamp,
        String correlationId
) {
}