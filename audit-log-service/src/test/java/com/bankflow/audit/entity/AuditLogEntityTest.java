
package com.bankflow.audit.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AuditLogEntityTest {

    @Test
    void shouldSetEventTimestampWhenItIsNull() {

        AuditLog auditLog = new AuditLog();

        auditLog.onCreate();

        assertNotNull(auditLog.getEventTimestamp());
    }

    @Test
    void shouldPreserveExistingEventTimestamp() {

        AuditLog auditLog = new AuditLog();

        Instant timestamp = Instant.parse("2026-01-01T10:00:00Z");
        auditLog.setEventTimestamp(timestamp);

        auditLog.onCreate();

        assertEquals(timestamp, auditLog.getEventTimestamp());
    }
}
