package com.bankflow.audit.config;

import com.bankflow.audit.dto.AuditEvent;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import org.springframework.util.backoff.FixedBackOff;
import com.bankflow.audit.dto.CustomerIssueEvent;
import com.bankflow.audit.utils.AuditConstants;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
@Configuration
public class KafkaConsumerConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConsumerConfig(
            KafkaProperties kafkaProperties) {

        this.kafkaProperties = kafkaProperties;
    }

    @Bean
    public ConsumerFactory<String, AuditEvent> consumerFactory() {

        var consumerProperties =
                kafkaProperties.buildConsumerProperties();

        consumerProperties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "audit-log-service-group");

        consumerProperties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");

        JacksonJsonDeserializer<AuditEvent>
                auditEventDeserializer =
                new JacksonJsonDeserializer<>(
                        AuditEvent.class);

        auditEventDeserializer.trustedPackages(
                "com.bankflow.audit.dto");

        auditEventDeserializer.ignoreTypeHeaders();

        return new DefaultKafkaConsumerFactory<>(
                consumerProperties,
                new StringDeserializer(),
                auditEventDeserializer);
    }

    // ---------------------------------------------------------
    // Main audit consumer error handler
    // ---------------------------------------------------------

    @Bean
    public CommonErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, AuditEvent> kafkaTemplate,
            @Value("${kafka.topic.audit.failure}")
            String failureTopic) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        failureTopic,
                                        record.partition()));

        /*
         * Original attempt + 3 retries.
         */
        FixedBackOff fixedBackOff =
                new FixedBackOff(
                        1000L,
                        3L);

        return new DefaultErrorHandler(
                recoverer,
                fixedBackOff);
    }

    // ---------------------------------------------------------
    // Replay consumer error handler
    // ---------------------------------------------------------

    @Bean
    public CommonErrorHandler replayErrorHandler() {

        /*
         * Do not retry replay failures.
         *
         * If a failure-topic message is malformed or cannot
         * be replayed, log the failure and move on.
         *
         * The Kafka record itself remains in the failure topic
         * according to Kafka's retention policy.
         */
        FixedBackOff fixedBackOff =
                new FixedBackOff(
                        0L,
                        0L);

        return new DefaultErrorHandler(
                fixedBackOff);
    }

    // ---------------------------------------------------------
    // Main audit consumer container
    // ---------------------------------------------------------

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AuditEvent>
            kafkaListenerContainerFactory(
                    ConsumerFactory<String, AuditEvent>
                            consumerFactory,
                    CommonErrorHandler kafkaErrorHandler) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                AuditEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                consumerFactory);

        factory.setCommonErrorHandler(
                kafkaErrorHandler);

        return factory;
    }

    // ---------------------------------------------------------
    // Failure replay consumer container
    // ---------------------------------------------------------

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AuditEvent>
            failureReplayKafkaListenerContainerFactory(
                    ConsumerFactory<String, AuditEvent>
                            consumerFactory,
                    CommonErrorHandler replayErrorHandler) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                AuditEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                consumerFactory);

        factory.setCommonErrorHandler(
                replayErrorHandler);

        return factory;
    }
    
    @Bean
    public ConsumerFactory<String, CustomerIssueEvent>
            customerIssueConsumerFactory() {

        var consumerProperties =
                kafkaProperties.buildConsumerProperties();

        consumerProperties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                AuditConstants.CUSTOMER_ISSUE_CONSUMER_GROUP);

        consumerProperties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");

        JacksonJsonDeserializer<CustomerIssueEvent> deserializer =
                new JacksonJsonDeserializer<>(CustomerIssueEvent.class);

        deserializer.trustedPackages("com.bankflow.audit.dto");
        deserializer.ignoreTypeHeaders();

        return new DefaultKafkaConsumerFactory<>(
                consumerProperties,
                new StringDeserializer(),
                deserializer);
    }
    
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, CustomerIssueEvent>
            customerIssueKafkaListenerContainerFactory(
                    ConsumerFactory<String, CustomerIssueEvent>
                            customerIssueConsumerFactory,
                    @Qualifier("kafkaErrorHandler")
                    CommonErrorHandler kafkaErrorHandler) {

        var factory =
                new ConcurrentKafkaListenerContainerFactory<
                        String, CustomerIssueEvent>();

        factory.setConsumerFactory(customerIssueConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }
}