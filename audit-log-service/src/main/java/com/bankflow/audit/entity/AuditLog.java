package com.bankflow.audit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "audit_logs",
        indexes = {
                @Index(
                        name = "idx_audit_event_type",
                        columnList = "event_type"),

                @Index(
                        name = "idx_audit_service_name",
                        columnList = "service_name"),

                @Index(
                        name = "idx_audit_resource",
                        columnList = "resource_type, resource_id"),

                @Index(
                        name = "idx_audit_timestamp",
                        columnList = "event_timestamp"),

                @Index(
                        name = "idx_audit_correlation_id",
                        columnList = "correlation_id")
        }
)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID auditId;

    /*
     * This is the Kafka event ID.
     *
     * It must be unique because Kafka can deliver
     * the same event more than once.
     */
    @Column(
            name = "event_id",
            nullable = false,
            unique = true)
    private UUID eventId;

    @Column(
            name = "event_type",
            nullable = false,
            length = 100)
    private String eventType;

    @Column(
            name = "service_name",
            nullable = false,
            length = 100)
    private String serviceName;

    @Column(
            name = "action",
            nullable = false,
            length = 100)
    private String action;

    @Column(
            name = "resource_type",
            nullable = false,
            length = 100)
    private String resourceType;

    @Column(
            name = "resource_id",
            nullable = false)
    private UUID resourceId;

    @Column(
            name = "actor_id")
    private UUID actorId;

    @Column(
            name = "actor_type",
            nullable = false,
            length = 50)
    private String actorType;

    @Column(
            name = "outcome",
            nullable = false,
            length = 30)
    private String outcome;

    @Column(
            name = "event_timestamp",
            nullable = false)
    private Instant eventTimestamp;

    @Column(
            name = "correlation_id",
            length = 100)
    private String correlationId;

    /*
     * Stored as text so that the same application
     * can work easily with both MySQL and H2.
     *
     * The value will contain JSON metadata.
     */
    @Column(
            name = "metadata",
            columnDefinition = "TEXT")
    private String metadata;

    @PrePersist
    public void onCreate() {

        if (eventTimestamp == null) {
            eventTimestamp = Instant.now();
        }
    }

    public UUID getAuditId() {
        return auditId;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public void setResourceId(UUID resourceId) {
        this.resourceId = resourceId;
    }

    public UUID getActorId() {
        return actorId;
    }

    public void setActorId(UUID actorId) {
        this.actorId = actorId;
    }

    public String getActorType() {
        return actorType;
    }

    public void setActorType(String actorType) {
        this.actorType = actorType;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public void setEventTimestamp(Instant eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }
}