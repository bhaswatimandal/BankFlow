package com.bankflow.audit.consumer;

import com.bankflow.audit.dto.AuditEvent;
import com.bankflow.audit.service.AuditLogService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.kafka.test.EmbeddedKafkaBroker;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(
        properties = {
                "spring.datasource.url=jdbc:h2:mem:audit-failure-test",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",

                "spring.kafka.consumer.group-id=audit-failure-test-group",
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
class AuditKafkaFailureHandlingIntegrationTest {

    private static final String AUDIT_TOPIC =
            "bankflow.audit";

    private static final String FAILURE_TOPIC =
            "bankflow.audit.failure";

    @Autowired
    private org.springframework.kafka.core.KafkaTemplate<String, AuditEvent>
            kafkaTemplate;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void shouldPublishFailedEventToFailureTopic()
            throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();

        AuditEvent auditEvent =
                createAuditEvent(eventId, resourceId);

        doThrow(
                new RuntimeException("Simulated audit persistence failure")
        )
        .when(auditLogService)
        .saveAuditEvent(any(AuditEvent.class));

        kafkaTemplate
                .send(
                        AUDIT_TOPIC,
                        resourceId.toString(),
                        auditEvent
                )
                .get();

        JacksonJsonDeserializer<AuditEvent> valueDeserializer =
                new JacksonJsonDeserializer<>(AuditEvent.class);

        valueDeserializer.trustedPackages(
                "com.bankflow.audit.dto"
        );

        valueDeserializer.ignoreTypeHeaders();

        Map<String, Object> consumerProperties =
                KafkaTestUtils.consumerProps(
                        "audit-failure-verification-group",
                        "false",
                        embeddedKafkaBroker
                );

        consumerProperties.put(
                "auto.offset.reset",
                "earliest"
        );

        Consumer<String, AuditEvent> consumer =
                new DefaultKafkaConsumerFactory<>(
                        consumerProperties,
                        new StringDeserializer(),
                        valueDeserializer
                ).createConsumer();

        try {

            consumer.subscribe(
                    java.util.List.of(FAILURE_TOPIC)
            );

            var records =
                    consumer.poll(
                            Duration.ofSeconds(10)
                    );

            assertNotNull(records);
            assertEquals(1, records.count());

            var failedRecord =
                    records.iterator().next();

            assertEquals(
                    FAILURE_TOPIC,
                    failedRecord.topic()
            );

            assertEquals(
                    resourceId.toString(),
                    failedRecord.key()
            );

            AuditEvent failedEvent =
                    failedRecord.value();

            assertNotNull(failedEvent);

            assertEquals(
                    eventId,
                    failedEvent.getEventId()
            );

            assertEquals(
                    "TRANSACTION_COMPLETED",
                    failedEvent.getEventType()
            );

        } finally {

            consumer.close();
        }
    }

    private AuditEvent createAuditEvent(
            UUID eventId,
            UUID resourceId) {

        AuditEvent auditEvent =
                new AuditEvent();

        auditEvent.setEventId(eventId);
        auditEvent.setEventType(
                "TRANSACTION_COMPLETED"
        );
        auditEvent.setServiceName(
                "transaction-service"
        );
        auditEvent.setAction(
                "TRANSACTION_COMPLETED"
        );
        auditEvent.setResourceType(
                "TRANSACTION"
        );
        auditEvent.setResourceId(resourceId);
        auditEvent.setActorType(
                "SYSTEM"
        );
        auditEvent.setOutcome(
                "SUCCESS"
        );
        auditEvent.setTimestamp(
                Instant.now()
        );

        auditEvent.setMetadata(
                Map.of(
                        "transactionType",
                        "TRANSFER",
                        "currency",
                        "INR"
                )
        );

        return auditEvent;
    }
}