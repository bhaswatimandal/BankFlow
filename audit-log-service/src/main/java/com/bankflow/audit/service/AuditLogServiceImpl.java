package com.bankflow.audit.service;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.dto.AuditLogResponse;
import com.bankflow.audit.dto.CustomerIssueEvent;
import com.bankflow.audit.entity.AuditLog;
import com.bankflow.audit.repository.AuditLogRepository;
import com.bankflow.audit.utils.AuditConstants;
import org.springframework.util.StringUtils;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private static final Logger log =
            LoggerFactory.getLogger(AuditLogServiceImpl.class);

    private final AuditLogRepository auditLogRepository;
    private final JsonMapper jsonMapper;

    public AuditLogServiceImpl(
            AuditLogRepository auditLogRepository,
            JsonMapper jsonMapper) {

        this.auditLogRepository = auditLogRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    @Transactional
    public void saveAuditEvent(AuditEvent auditEvent) {

        log.debug(
                "Processing audit event. eventId={}, eventType={}, sourceService={}",
                auditEvent.getEventId(),
                auditEvent.getEventType(),
                auditEvent.getServiceName());

        if (auditLogRepository
                .findByEventId(auditEvent.getEventId())
                .isPresent()) {

            log.info(
                    "Audit event already exists. Skipping duplicate. eventId={}",
                    auditEvent.getEventId());

            return;
        }

        AuditLog auditLog = new AuditLog();

        auditLog.setEventId(
                auditEvent.getEventId());

        auditLog.setEventType(
                auditEvent.getEventType());

        auditLog.setServiceName(
                auditEvent.getServiceName());

        auditLog.setAction(
                auditEvent.getAction());

        auditLog.setResourceType(
                auditEvent.getResourceType());

        auditLog.setResourceId(
                auditEvent.getResourceId());

        auditLog.setActorId(
                auditEvent.getActorId());

        auditLog.setActorType(
                auditEvent.getActorType());

        auditLog.setOutcome(
                auditEvent.getOutcome());

        auditLog.setEventTimestamp(
                auditEvent.getTimestamp());

        auditLog.setCorrelationId(
                auditEvent.getCorrelationId());

        auditLog.setMetadata(
                serializeMetadata(auditEvent));

        try {

            auditLogRepository.saveAndFlush(
                    auditLog);

        } catch (DataIntegrityViolationException exception) {

            /*
             * Handles the race condition where two consumers
             * process the same event at nearly the same time.
             *
             * The unique event_id constraint ensures that
             * only one audit record can be stored.
             */
            if (auditLogRepository
                    .findByEventId(
                            auditEvent.getEventId())
                    .isPresent()) {

                log.info(
                        "Duplicate audit event detected during concurrent processing. " +
                        "Skipping event. eventId={}",
                        auditEvent.getEventId());

                return;
            }

            throw exception;
        }

        log.info(
                "Audit event stored successfully. eventId={}, eventType={}, serviceName={}",
                auditEvent.getEventId(),
                auditEvent.getEventType(),
                auditEvent.getServiceName());
    }

    private String serializeMetadata(
            AuditEvent auditEvent) {

        if (auditEvent.getMetadata() == null
                || auditEvent.getMetadata().isEmpty()) {

            return null;
        }

        try {

            return jsonMapper.writeValueAsString(
                    auditEvent.getMetadata());

        } catch (JacksonException exception) {

            log.error(
                    "Failed to serialize audit metadata. eventId={}",
                    auditEvent.getEventId(),
                    exception);

            throw new IllegalArgumentException(
                    "Unable to serialize audit event metadata",
                    exception);
        }
    }
    
    @Override
    @Transactional
    public void saveCustomerIssueEvent(CustomerIssueEvent event) {

        if (event == null
                || event.getEventId() == null
                || event.getIssueId() == null
                || event.getCustomerId() == null
                || event.getEventType() == null
                || event.getEventType().isBlank()
                || event.getOccurredAt() == null) {

            throw new IllegalArgumentException(
                    "Invalid customer issue audit event");
        }

        AuditEvent auditEvent = new AuditEvent();

        auditEvent.setEventId(event.getEventId());
        auditEvent.setEventType(event.getEventType());

        auditEvent.setServiceName(
                AuditConstants.CUSTOMER_ISSUE_SERVICE_NAME);

        auditEvent.setAction(event.getEventType());

        auditEvent.setResourceType(
                AuditConstants.RESOURCE_TYPE_CUSTOMER_ISSUE);

        auditEvent.setResourceId(event.getIssueId());

        // The incoming event does not identify the actual operator/actor.
        auditEvent.setActorId(null);
        auditEvent.setActorType(AuditConstants.ACTOR_TYPE_SYSTEM);

        // Indicates successful publication of the lifecycle event,
        // not necessarily successful resolution of the issue.
        auditEvent.setOutcome(AuditConstants.OUTCOME_SUCCESS);

        auditEvent.setTimestamp(event.getOccurredAt());

        auditEvent.setMetadata(Map.of(
                "customerId", event.getCustomerId().toString(),
                "issueStatus", event.getStatus() != null
                        ? event.getStatus()
                        : "UNKNOWN"
        ));

        saveAuditEvent(auditEvent);
    }
    
    @Override
    public Page<AuditLogResponse> getAuditLogs(
            String serviceName,
            String eventType,
            String actorType,
            String outcome,
            Pageable pageable) {

        try {
            Specification<AuditLog> specification =
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.conjunction();

            if (StringUtils.hasText(serviceName)) {
                specification = specification.and(
                        (root, query, cb) ->
                                cb.equal(
                                        cb.lower(root.get("serviceName")),
                                        serviceName.trim().toLowerCase()
                                )
                );
            }

            if (StringUtils.hasText(eventType)) {
                specification = specification.and(
                        (root, query, cb) ->
                                cb.equal(
                                        cb.lower(root.get("eventType")),
                                        eventType.trim().toLowerCase()
                                )
                );
            }

            if (StringUtils.hasText(actorType)) {
                specification = specification.and(
                        (root, query, cb) ->
                                cb.equal(
                                        cb.lower(root.get("actorType")),
                                        actorType.trim().toLowerCase()
                                )
                );
            }

            if (StringUtils.hasText(outcome)) {
                specification = specification.and(
                        (root, query, cb) ->
                                cb.equal(
                                        cb.lower(root.get("outcome")),
                                        outcome.trim().toLowerCase()
                                )
                );
            }

            return auditLogRepository
                    .findAll(specification, pageable)
                    .map(log -> new AuditLogResponse(
                            log.getAuditId(),
                            log.getEventId(),
                            log.getEventType(),
                            log.getServiceName(),
                            log.getAction(),
                            log.getResourceType(),
                            log.getResourceId(),
                            log.getActorId(),
                            log.getActorType(),
                            log.getOutcome(),
                            log.getEventTimestamp(),
                            log.getCorrelationId()
                    ));

        } catch (Exception exception) {
            log.error("Failed to retrieve audit logs", exception);
            throw new RuntimeException("Unable to retrieve audit logs", exception);
        }
    }
}