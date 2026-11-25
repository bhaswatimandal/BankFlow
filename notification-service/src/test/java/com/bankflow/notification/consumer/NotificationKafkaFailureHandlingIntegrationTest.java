package com.bankflow.notification.consumer;

import com.bankflow.notification.dto.NotificationEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
        partitions = 3,
        topics = {
                "bankflow.notification",
                "bankflow.notification.failure"
        },
        bootstrapServersProperty =
                "spring.kafka.bootstrap-servers")
class NotificationKafkaFailureHandlingIntegrationTest {

    private static final String NOTIFICATION_TOPIC =
            "bankflow.notification";

    private static final String FAILURE_TOPIC =
            "bankflow.notification.failure";

    @Autowired
    private KafkaTemplate<String, NotificationEvent>
            kafkaTemplate;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void shouldPublishFailedEventToFailureTopic()
            throws Exception {

        /*
         * eventId is deliberately missing.
         *
         * NotificationService will reject the event,
         * causing Kafka error handling to retry it and
         * eventually publish it to the failure topic.
         */
        NotificationEvent invalidEvent =
                new NotificationEvent();

        invalidEvent.setNotificationType(
                "TRANSACTION_DEBITED");

        invalidEvent.setCustomerId(
                UUID.randomUUID());

        kafkaTemplate
                .send(
                        NOTIFICATION_TOPIC,
                        UUID.randomUUID().toString(),
                        invalidEvent)
                .get();

        Consumer<String, byte[]> failureConsumer =
                createFailureConsumer();

        try {

            failureConsumer.subscribe(
                    List.of(FAILURE_TOPIC));

            var failureRecord =
                    KafkaTestUtils.getSingleRecord(
                            failureConsumer,
                            FAILURE_TOPIC,
                            Duration.ofSeconds(15));

            assertNotNull(
                    failureRecord,
                    "Failed event should be published to failure topic");

        } finally {

            failureConsumer.close();
        }
    }

    private Consumer<String, byte[]>
    createFailureConsumer() {

        Map<String, Object> consumerProperties =
                KafkaTestUtils.consumerProps(
                        "notification-failure-test-"
                                + UUID.randomUUID(),
                        "false",
                        embeddedKafka);

        consumerProperties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");

        return new org.springframework.kafka.core.DefaultKafkaConsumerFactory<>(
                consumerProperties,
                new StringDeserializer(),
                new ByteArrayDeserializer())
                .createConsumer();
    }
}