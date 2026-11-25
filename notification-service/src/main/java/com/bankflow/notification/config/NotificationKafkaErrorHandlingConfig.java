package com.bankflow.notification.config;

import com.bankflow.notification.dto.NotificationEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class NotificationKafkaErrorHandlingConfig {

    private final KafkaProperties kafkaProperties;

    public NotificationKafkaErrorHandlingConfig(
            KafkaProperties kafkaProperties) {

        this.kafkaProperties = kafkaProperties;
    }

    @Bean
    public ProducerFactory<String, NotificationEvent>
    notificationFailureProducerFactory() {

        var producerProperties =
                kafkaProperties.buildProducerProperties();

        producerProperties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);

        producerProperties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JacksonJsonSerializer.class);

        return new DefaultKafkaProducerFactory<>(
                producerProperties);
    }

    @Bean
    public KafkaTemplate<String, NotificationEvent>
    notificationFailureKafkaTemplate(
            ProducerFactory<String, NotificationEvent>
                    notificationFailureProducerFactory) {

        return new KafkaTemplate<>(
                notificationFailureProducerFactory);
    }

    @Bean
    public NewTopic notificationFailureTopic(
            @Value("${kafka.topic.notification.failure}")
            String failureTopic,
            @Value("${kafka.topic.notification.partitions}")
            int partitions,
            @Value("${kafka.topic.notification.replication-factor}")
            int replicationFactor) {

        return TopicBuilder
                .name(failureTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public CommonErrorHandler notificationKafkaErrorHandler(
            KafkaOperations<String, NotificationEvent>
                    notificationFailureKafkaTemplate,
            @Value("${kafka.topic.notification.failure}")
            String failureTopic) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        notificationFailureKafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        failureTopic,
                                        record.partition()));

        FixedBackOff fixedBackOff =
                new FixedBackOff(
                        1000L,
                        3L);

        return new DefaultErrorHandler(
                recoverer,
                fixedBackOff);
    }
}