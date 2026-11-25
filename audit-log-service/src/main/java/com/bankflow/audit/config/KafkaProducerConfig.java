package com.bankflow.audit.config;

import com.bankflow.audit.dto.AuditEvent;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

@Configuration
public class KafkaProducerConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaProducerConfig(
            KafkaProperties kafkaProperties) {

        this.kafkaProperties = kafkaProperties;
    }

    @Bean
    public ProducerFactory<String, AuditEvent> producerFactory() {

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
    public KafkaTemplate<String, AuditEvent> kafkaTemplate(
            ProducerFactory<String, AuditEvent> producerFactory) {

        return new KafkaTemplate<>(
                producerFactory);
    }
}