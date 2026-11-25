
package com.bankflow.audit.service;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.dto.CustomerIssueEvent;
import com.bankflow.audit.entity.AuditLog;
import com.bankflow.audit.repository.AuditLogRepository;
import com.bankflow.audit.utils.AuditConstants;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private JsonMapper jsonMapper;

    @InjectMocks
    private AuditLogServiceImpl auditLogService;

    private AuditEvent createAuditEvent() {
        AuditEvent event = new AuditEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("TRANSACTION_CREATED");
        event.setServiceName("TRANSACTION_SERVICE");
        event.setAction("CREATE_TRANSACTION");
        event.setResourceType("TRANSACTION");
        event.setResourceId(UUID.randomUUID());
        event.setActorId(UUID.randomUUID());
        event.setActorType(AuditConstants.ACTOR_TYPE_CUSTOMER);
        event.setOutcome(AuditConstants.OUTCOME_SUCCESS);
        event.setTimestamp(Instant.now());
        event.setCorrelationId("correlation-123");
        event.setMetadata(Map.of("amount", "1000"));

        return event;
    }

    @Test
    void shouldSaveAuditEventSuccessfully() throws Exception {

        AuditEvent event = createAuditEvent();

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty());

        when(jsonMapper.writeValueAsString(event.getMetadata()))
                .thenReturn("{\"amount\":\"1000\"}");

        auditLogService.saveAuditEvent(event);

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).saveAndFlush(captor.capture());

        AuditLog saved = captor.getValue();

        assertEquals(event.getEventId(), saved.getEventId());
        assertEquals(event.getEventType(), saved.getEventType());
        assertEquals(event.getServiceName(), saved.getServiceName());
        assertEquals(event.getAction(), saved.getAction());
        assertEquals(event.getResourceType(), saved.getResourceType());
        assertEquals(event.getResourceId(), saved.getResourceId());
        assertEquals(event.getActorId(), saved.getActorId());
        assertEquals(event.getActorType(), saved.getActorType());
        assertEquals(event.getOutcome(), saved.getOutcome());
        assertEquals(event.getTimestamp(), saved.getEventTimestamp());
        assertEquals(event.getCorrelationId(), saved.getCorrelationId());
        assertEquals("{\"amount\":\"1000\"}", saved.getMetadata());
    }

    @Test
    void shouldSkipDuplicateAuditEvent() {

        AuditEvent event = createAuditEvent();

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.of(new AuditLog()));

        auditLogService.saveAuditEvent(event);

        verify(auditLogRepository, never()).saveAndFlush(any());
        verifyNoInteractions(jsonMapper);
    }

    @Test
    void shouldSaveAuditEventWithNullMetadata() {

        AuditEvent event = createAuditEvent();
        event.setMetadata(null);

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty());

        auditLogService.saveAuditEvent(event);

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).saveAndFlush(captor.capture());

        assertNull(captor.getValue().getMetadata());
        verifyNoInteractions(jsonMapper);
    }

    @Test
    void shouldSaveAuditEventWithEmptyMetadata() {

        AuditEvent event = createAuditEvent();
        event.setMetadata(Map.of());

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty());

        auditLogService.saveAuditEvent(event);

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).saveAndFlush(captor.capture());

        assertNull(captor.getValue().getMetadata());
        verifyNoInteractions(jsonMapper);
    }

    @Test
    void shouldIgnoreConcurrentDuplicateWhenRecordAlreadyExists()
            throws Exception {

        AuditEvent event = createAuditEvent();

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new AuditLog()));

        doThrow(new DataIntegrityViolationException("Duplicate event"))
                .when(auditLogRepository).saveAndFlush(any(AuditLog.class));

        assertDoesNotThrow(() -> auditLogService.saveAuditEvent(event));

        verify(auditLogRepository, times(2))
                .findByEventId(event.getEventId());
    }

    @Test
    void shouldRethrowIntegrityViolationWhenEventDoesNotExist()
            throws Exception {

        AuditEvent event = createAuditEvent();

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty());

        doThrow(new DataIntegrityViolationException("Database constraint error"))
                .when(auditLogRepository).saveAndFlush(any(AuditLog.class));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> auditLogService.saveAuditEvent(event));

        verify(auditLogRepository, times(2))
                .findByEventId(event.getEventId());
    }

    @Test
    void shouldConvertCustomerIssueEventAndSaveAuditEvent()
            throws Exception {

        CustomerIssueEvent event = new CustomerIssueEvent();

        UUID eventId = UUID.randomUUID();
        UUID issueId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Instant occurredAt = Instant.now();

        event.setEventId(eventId);
        event.setIssueId(issueId);
        event.setCustomerId(customerId);
        event.setEventType("ISSUE_CREATED");
        event.setStatus("OPEN");
        event.setOccurredAt(occurredAt);

        when(auditLogRepository.findByEventId(eventId))
                .thenReturn(Optional.empty());

        when(jsonMapper.writeValueAsString(any()))
                .thenReturn("{\"customerId\":\"" + customerId
                        + "\",\"issueStatus\":\"OPEN\"}");

        auditLogService.saveCustomerIssueEvent(event);

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).saveAndFlush(captor.capture());

        AuditLog saved = captor.getValue();

        assertEquals(eventId, saved.getEventId());
        assertEquals("ISSUE_CREATED", saved.getEventType());
        assertEquals(AuditConstants.CUSTOMER_ISSUE_SERVICE_NAME,
                saved.getServiceName());
        assertEquals("ISSUE_CREATED", saved.getAction());
        assertEquals(AuditConstants.RESOURCE_TYPE_CUSTOMER_ISSUE,
                saved.getResourceType());
        assertEquals(issueId, saved.getResourceId());
        assertNull(saved.getActorId());
        assertEquals(AuditConstants.ACTOR_TYPE_SYSTEM,
                saved.getActorType());
        assertEquals(AuditConstants.OUTCOME_SUCCESS, saved.getOutcome());
        assertEquals(occurredAt, saved.getEventTimestamp());
        assertTrue(saved.getMetadata().contains(customerId.toString()));
    }

    @Test
    void shouldUseUnknownStatusWhenCustomerIssueStatusIsNull()
            throws Exception {

        CustomerIssueEvent event = new CustomerIssueEvent();

        event.setEventId(UUID.randomUUID());
        event.setIssueId(UUID.randomUUID());
        event.setCustomerId(UUID.randomUUID());
        event.setEventType("ISSUE_UPDATED");
        event.setStatus(null);
        event.setOccurredAt(Instant.now());

        when(auditLogRepository.findByEventId(event.getEventId()))
                .thenReturn(Optional.empty());

        when(jsonMapper.writeValueAsString(any()))
                .thenReturn("{\"issueStatus\":\"UNKNOWN\"}");

        auditLogService.saveCustomerIssueEvent(event);

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).saveAndFlush(captor.capture());

        assertTrue(captor.getValue().getMetadata().contains("UNKNOWN"));
    }

    @Test
    void shouldRejectNullCustomerIssueEvent() {

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(null));

        verifyNoInteractions(auditLogRepository, jsonMapper);
    }

    @Test
    void shouldRejectCustomerIssueEventWithoutEventId() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setEventId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    @Test
    void shouldRejectCustomerIssueEventWithoutIssueId() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setIssueId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    @Test
    void shouldRejectCustomerIssueEventWithoutCustomerId() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setCustomerId(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    @Test
    void shouldRejectCustomerIssueEventWithoutEventType() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setEventType(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    @Test
    void shouldRejectCustomerIssueEventWithBlankEventType() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setEventType("   ");

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    @Test
    void shouldRejectCustomerIssueEventWithoutOccurredAt() {

        CustomerIssueEvent event = createValidCustomerIssueEvent();
        event.setOccurredAt(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> auditLogService.saveCustomerIssueEvent(event));
    }

    private CustomerIssueEvent createValidCustomerIssueEvent() {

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
