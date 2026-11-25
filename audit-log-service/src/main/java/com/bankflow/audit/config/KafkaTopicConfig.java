package com.bankflow.audit.config;

import org.apache.kafka.clients.admin.NewTopic;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${kafka.topic.audit}")
    private String auditTopic;

    @Value("${kafka.topic.audit.partitions}")
    private int partitions;

    @Value("${kafka.topic.audit.replication-factor}")
    private int replicationFactor;

    @Bean
    public NewTopic auditTopic() {

        return TopicBuilder
                .name(auditTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }
}