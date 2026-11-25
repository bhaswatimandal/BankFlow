
package com.bankflow.notification.config;

import com.bankflow.notification.dto.NotificationEvent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class NotificationKafkaErrorHandlingConfigTest {

    private final NotificationKafkaErrorHandlingConfig config =
            new NotificationKafkaErrorHandlingConfig(new KafkaProperties());

    @Test
    void shouldCreateFailureProducerFactory() {
        var factory = config.notificationFailureProducerFactory();

        assertNotNull(factory);
        assertInstanceOf(DefaultKafkaProducerFactory.class, factory);
    }

    @Test
    void shouldCreateFailureKafkaTemplate() {
        var producerFactory = config.notificationFailureProducerFactory();

        KafkaTemplate<String, NotificationEvent> template =
                config.notificationFailureKafkaTemplate(producerFactory);

        assertNotNull(template);
    }

    @Test
    void shouldCreateFailureTopic() {
        var topic = config.notificationFailureTopic(
                "bankflow.notification.failure",
                3,
                1);

        assertNotNull(topic);
        assertEquals("bankflow.notification.failure", topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals(1, topic.replicationFactor());
    }

    @Test
    void shouldCreateKafkaErrorHandler() {
        KafkaOperations<String, NotificationEvent> operations =
                mock(KafkaOperations.class);

        CommonErrorHandler errorHandler =
                config.notificationKafkaErrorHandler(
                        operations,
                        "bankflow.notification.failure");

        assertNotNull(errorHandler);
    }
}
