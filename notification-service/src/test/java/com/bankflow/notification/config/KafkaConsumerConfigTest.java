
package com.bankflow.notification.config;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.dto.NotificationEvent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class KafkaConsumerConfigTest {

    private final KafkaConsumerConfig config =
            new KafkaConsumerConfig(new KafkaProperties());

    @Test
    void shouldCreateNotificationConsumerFactory() {
        var factory = config.notificationConsumerFactory();

        assertNotNull(factory);
        assertInstanceOf(DefaultKafkaConsumerFactory.class, factory);

        Map<String, Object> properties =
                ((DefaultKafkaConsumerFactory<String, NotificationEvent>) factory)
                        .getConfigurationProperties();

        assertEquals(
                "com.bankflow.notification.dto.NotificationEvent",
                properties.get(
                        org.springframework.kafka.support.serializer.JacksonJsonDeserializer.VALUE_DEFAULT_TYPE));

        assertEquals(
                "com.bankflow.notification.dto",
                properties.get(
                        org.springframework.kafka.support.serializer.JacksonJsonDeserializer.TRUSTED_PACKAGES));

        assertEquals(
                false,
                properties.get(
                        org.springframework.kafka.support.serializer.JacksonJsonDeserializer.USE_TYPE_INFO_HEADERS));
    }

    @Test
    void shouldCreateCustomerIssueConsumerFactory() {
        var factory = config.customerIssueConsumerFactory();

        assertNotNull(factory);
        assertInstanceOf(DefaultKafkaConsumerFactory.class, factory);

        Map<String, Object> properties =
                ((DefaultKafkaConsumerFactory<String, CustomerIssueEvent>) factory)
                        .getConfigurationProperties();

        assertEquals(
                CustomerIssueEvent.class.getName(),
                properties.get(
                        org.springframework.kafka.support.serializer.JacksonJsonDeserializer.VALUE_DEFAULT_TYPE));

        assertEquals(
                "com.bankflow.notification.dto",
                properties.get(
                        org.springframework.kafka.support.serializer.JacksonJsonDeserializer.TRUSTED_PACKAGES));
    }

    @Test
    void shouldCreateNotificationListenerContainerFactory() {
        var consumerFactory = config.notificationConsumerFactory();

        CommonErrorHandler errorHandler = mock(CommonErrorHandler.class);

        ConcurrentKafkaListenerContainerFactory<String, NotificationEvent>
                factory =
                config.notificationKafkaListenerContainerFactory(
                        consumerFactory, errorHandler);

        assertNotNull(factory);
        assertSame(consumerFactory, factory.getConsumerFactory());
    }

    @Test
    void shouldCreateCustomerIssueListenerContainerFactory() {
        var consumerFactory = config.customerIssueConsumerFactory();

        CommonErrorHandler errorHandler = mock(CommonErrorHandler.class);

        ConcurrentKafkaListenerContainerFactory<String, CustomerIssueEvent>
                factory =
                config.customerIssueKafkaListenerContainerFactory(
                        consumerFactory, errorHandler);

        assertNotNull(factory);
        assertSame(consumerFactory, factory.getConsumerFactory());
    }
}
