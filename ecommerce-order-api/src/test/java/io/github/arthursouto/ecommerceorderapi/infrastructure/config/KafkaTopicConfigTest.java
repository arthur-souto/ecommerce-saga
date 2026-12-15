package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTopicConfigTest {

    @Test
    void buildsTopicFromConfiguredValues() {
        NewTopic topic = new KafkaTopicConfig().orderTopic("order-events", 1, 3);

        assertThat(topic.name()).isEqualTo("order-events");
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
        assertThat(topic.numPartitions()).isEqualTo(3);
    }

    @Test
    void buildsDlqTopicFromConfiguredValues() {
        NewTopic topic = new KafkaTopicConfig().orderDlqTopic("order-events-dlq", 1, 3);

        assertThat(topic.name()).isEqualTo("order-events-dlq");
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
        assertThat(topic.numPartitions()).isEqualTo(3);
    }
}
