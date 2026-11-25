package com.bankflow.notification.config;

import com.bankflow.notification.dto.CustomerIssueEvent;
import com.bankflow.notification.dto.NotificationEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

@Configuration
public class KafkaConsumerConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConsumerConfig(
            KafkaProperties kafkaProperties) {

        this.kafkaProperties = kafkaProperties;
    }

    @Bean
    public ConsumerFactory<String, NotificationEvent>
    notificationConsumerFactory() {

        var consumerProperties =
                kafkaProperties.buildConsumerProperties();

        consumerProperties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class);

        consumerProperties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class);

        consumerProperties.put(
                ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS,
                StringDeserializer.class);

        consumerProperties.put(
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS,
                JacksonJsonDeserializer.class);

        consumerProperties.put(
                JacksonJsonDeserializer.VALUE_DEFAULT_TYPE,
                NotificationEvent.class.getName());

        consumerProperties.put(
                JacksonJsonDeserializer.TRUSTED_PACKAGES,
                "com.bankflow.notification.dto");

        /*
         * Important:
         *
         * Transaction Service and Notification Service have
         * different NotificationEvent package names.
         *
         * Ignore Kafka type headers and always deserialize
         * the message into this service's NotificationEvent.
         */
        consumerProperties.put(
                JacksonJsonDeserializer.USE_TYPE_INFO_HEADERS,
                false);

        return new DefaultKafkaConsumerFactory<>(
                consumerProperties);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String, NotificationEvent>
    notificationKafkaListenerContainerFactory(
            ConsumerFactory<String, NotificationEvent>
                    notificationConsumerFactory,
            org.springframework.kafka.listener.CommonErrorHandler
                    notificationKafkaErrorHandler) {

        var factory =
                new ConcurrentKafkaListenerContainerFactory<
                        String, NotificationEvent>();

        factory.setConsumerFactory(
                notificationConsumerFactory);

        factory.setCommonErrorHandler(
                notificationKafkaErrorHandler);

        return factory;
    }
    @Bean
    public ConsumerFactory<String, CustomerIssueEvent>
    customerIssueConsumerFactory() {

        var consumerProperties =
                kafkaProperties.buildConsumerProperties();

        consumerProperties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class);

        consumerProperties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class);

        consumerProperties.put(
                ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS,
                StringDeserializer.class);

        consumerProperties.put(
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS,
                JacksonJsonDeserializer.class);

        consumerProperties.put(
                JacksonJsonDeserializer.VALUE_DEFAULT_TYPE,
                CustomerIssueEvent.class.getName());

        consumerProperties.put(
                JacksonJsonDeserializer.TRUSTED_PACKAGES,
                "com.bankflow.notification.dto");

        consumerProperties.put(
                JacksonJsonDeserializer.USE_TYPE_INFO_HEADERS,
                false);

        return new DefaultKafkaConsumerFactory<>(
                consumerProperties);
    }
    
    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String, CustomerIssueEvent>
    customerIssueKafkaListenerContainerFactory(
            ConsumerFactory<String, CustomerIssueEvent>
                    customerIssueConsumerFactory,
            org.springframework.kafka.listener.CommonErrorHandler
                    notificationKafkaErrorHandler) {

        var factory =
                new ConcurrentKafkaListenerContainerFactory<
                        String, CustomerIssueEvent>();

        factory.setConsumerFactory(
                customerIssueConsumerFactory);

        factory.setCommonErrorHandler(
                notificationKafkaErrorHandler);

        return factory;
    }
}