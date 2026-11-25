
package com.bankflow.fraud.config;

import com.bankflow.fraud.dto.FraudNotificationEvent;
import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class FraudKafkaProducerConfig {

    @Bean
    public ProducerFactory<String, FraudNotificationEvent>
    fraudNotificationProducerFactory(KafkaProperties kafkaProperties) {

        Map<String, Object> properties =
                new HashMap<>(kafkaProperties.buildProducerProperties());

        properties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class);

        return new DefaultKafkaProducerFactory<>(properties);
    }

    @Bean
    public KafkaTemplate<String, FraudNotificationEvent>
    fraudNotificationKafkaTemplate(
            ProducerFactory<String, FraudNotificationEvent>
                    fraudNotificationProducerFactory) {

        return new KafkaTemplate<>(fraudNotificationProducerFactory);
    }
}
