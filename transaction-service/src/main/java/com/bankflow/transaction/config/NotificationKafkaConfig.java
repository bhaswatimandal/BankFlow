package com.bankflow.transaction.config;

import com.bankflow.transaction.dto.NotificationEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.config.TopicBuilder;
import org.apache.kafka.clients.admin.NewTopic;

@Configuration
public class NotificationKafkaConfig {

    private final KafkaProperties kafkaProperties;

    public NotificationKafkaConfig(
            KafkaProperties kafkaProperties) {
        this.kafkaProperties = kafkaProperties;
    }

    @Bean
    public ProducerFactory<String, NotificationEvent>
    notificationProducerFactory() {

        var producerProperties =
                kafkaProperties.buildProducerProperties();

        producerProperties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        producerProperties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JacksonJsonSerializer.class
        );

        return new DefaultKafkaProducerFactory<>(
                producerProperties
        );
    }

    @Bean
    public KafkaTemplate<String, NotificationEvent>
    notificationKafkaTemplate(
            ProducerFactory<String, NotificationEvent>
                    notificationProducerFactory) {

        return new KafkaTemplate<>(
                notificationProducerFactory
        );
    }

    @Bean
    public NewTopic notificationTopic(
            @Value("${kafka.topic.notification}")
            String notificationTopic,

            @Value("${kafka.topic.notification.partitions}")
            int partitions,

            @Value("${kafka.topic.notification.replication-factor}")
            int replicationFactor) {

        return TopicBuilder
                .name(notificationTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }
}