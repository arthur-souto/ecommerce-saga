package io.github.arthursouto.ecommercestockapi.infrastructure.config;

import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaConfigTest {

    private final Map<String, String> dlqByTopic = Map.of(
            "order-events", "order-events-dlq",
            "product-events", "product-events-dlq");

    @Test
    void sendsFailedRecordToTheDlqOfItsTopic() {
        assertThat(KafkaConfig.deadLetterDestination(dlqByTopic, "order-events"))
                .isEqualTo(new TopicPartition("order-events-dlq", -1));
        assertThat(KafkaConfig.deadLetterDestination(dlqByTopic, "product-events"))
                .isEqualTo(new TopicPartition("product-events-dlq", -1));
    }
}
