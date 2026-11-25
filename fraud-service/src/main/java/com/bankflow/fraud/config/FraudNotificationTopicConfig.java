
package com.bankflow.fraud.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class FraudNotificationTopicConfig {

    @Bean
    public NewTopic fraudNotificationTopic(
            @Value("${kafka.topic.fraud-notifications}") String topic,
            @Value("${kafka.topic.fraud-notifications.partitions:3}") int partitions,
            @Value("${kafka.topic.fraud-notifications.replication-factor:1}") int replicationFactor) {

        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }
}
