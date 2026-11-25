package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.entity.AuditLog;
import com.bankflow.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
        properties = {
                "spring.datasource.url=jdbc:h2:mem:audit-test",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",

                "spring.kafka.consumer.group-id=audit-log-test-group",
                "spring.kafka.consumer.auto-offset-reset=earliest",

                "kafka.topic.audit=bankflow.audit",
                "kafka.topic.audit.failure=bankflow.audit.failure",
                
                "bankflow.jwt.secret=YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXoxMjM0NTY3OA==",
                "bankflow.jwt.issuer=bankflow-auth",
        }
)
@ActiveProfiles("test")
@EmbeddedKafka(
        partitions = 3,
        topics = {
                "bankflow.audit",
                "bankflow.audit.failure"
        },
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
class AuditKafkaConsumerIntegrationTest {

    private static final String AUDIT_TOPIC = "bankflow.audit";

    @Autowired
    private KafkaTemplate<String, AuditEvent> kafkaTemplate;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @BeforeEach
    void cleanDatabase() {
        auditLogRepository.deleteAll();
        auditLogRepository.flush();
    }

    @Test
    void shouldConsumeAuditEventAndPersistIt() throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        AuditEvent auditEvent = createAuditEvent(
                eventId,
                resourceId
        );

        kafkaTemplate
                .send(
                        AUDIT_TOPIC,
                        resourceId.toString(),
                        auditEvent
                )
                .get();

        AuditLog savedAuditLog =
                waitForAuditLog(eventId);

        assertNotNull(savedAuditLog);

        assertEquals(
                eventId,
                savedAuditLog.getEventId()
        );

        assertEquals(
                "TRANSACTION_COMPLETED",
                savedAuditLog.getEventType()
        );

        assertEquals(
                "transaction-service",
                savedAuditLog.getServiceName()
        );

        assertEquals(
                "TRANSACTION_COMPLETED",
                savedAuditLog.getAction()
        );

        assertEquals(
                "TRANSACTION",
                savedAuditLog.getResourceType()
        );

        assertEquals(
                resourceId,
                savedAuditLog.getResourceId()
        );

        assertEquals(
                "SYSTEM",
                savedAuditLog.getActorType()
        );

        assertEquals(
                "SUCCESS",
                savedAuditLog.getOutcome()
        );

        assertEquals(
                1,
                auditLogRepository.count()
        );
    }

    @Test
    void shouldIgnoreDuplicateAuditEvent() throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        AuditEvent auditEvent = createAuditEvent(
                eventId,
                resourceId
        );

        kafkaTemplate
                .send(
                        AUDIT_TOPIC,
                        resourceId.toString(),
                        auditEvent
                )
                .get();

        kafkaTemplate
                .send(
                        AUDIT_TOPIC,
                        resourceId.toString(),
                        auditEvent
                )
                .get();

        waitForAuditLog(eventId);

        waitForAuditLogCount(1);

        assertEquals(
                1,
                auditLogRepository.count()
        );
    }

    private AuditEvent createAuditEvent(
            UUID eventId,
            UUID resourceId) {

        AuditEvent auditEvent = new AuditEvent();

        auditEvent.setEventId(eventId);
        auditEvent.setEventType("TRANSACTION_COMPLETED");
        auditEvent.setServiceName("transaction-service");
        auditEvent.setAction("TRANSACTION_COMPLETED");
        auditEvent.setResourceType("TRANSACTION");
        auditEvent.setResourceId(resourceId);
        auditEvent.setActorType("SYSTEM");
        auditEvent.setOutcome("SUCCESS");
        auditEvent.setTimestamp(Instant.now());

        auditEvent.setMetadata(
                Map.of(
                        "transactionType", "TRANSFER",
                        "currency", "INR"
                )
        );

        return auditEvent;
    }

    private AuditLog waitForAuditLog(
            UUID eventId) throws InterruptedException {

        long timeoutMillis =
                Duration.ofSeconds(10).toMillis();

        long startTime =
                System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime
                < timeoutMillis) {

            var auditLog =
                    auditLogRepository.findByEventId(eventId);

            if (auditLog.isPresent()) {
                return auditLog.get();
            }

            Thread.sleep(100);
        }

        throw new AssertionError(
                "Audit log was not persisted within timeout. eventId="
                        + eventId
        );
    }

    private void waitForAuditLogCount(
            long expectedCount) throws InterruptedException {

        long timeoutMillis =
                Duration.ofSeconds(10).toMillis();

        long startTime =
                System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime
                < timeoutMillis) {

            if (auditLogRepository.count() == expectedCount) {
                return;
            }

            Thread.sleep(100);
        }

        throw new AssertionError(
                "Expected audit log count "
                        + expectedCount
                        + " but found "
                        + auditLogRepository.count()
        );
    }
}