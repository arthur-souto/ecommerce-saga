package io.github.arthursouto.ecommercestockapi.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTopicConfigTest {

    @Test
    void buildsTopicFromConfiguredValues() {
        NewTopic topic = new KafkaTopicConfig().stockTopic("stock-events", 1, 3);

        assertThat(topic.name()).isEqualTo("stock-events");
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
        assertThat(topic.numPartitions()).isEqualTo(3);
    }

    @Test
    void buildsDlqTopicFromConfiguredValues() {
        NewTopic topic = new KafkaTopicConfig().stockDlqTopic("stock-events-dlq", 1, 3);

        assertThat(topic.name()).isEqualTo("stock-events-dlq");
        assertThat(topic.replicationFactor()).isEqualTo((short) 1);
        assertThat(topic.numPartitions()).isEqualTo(3);
    }
}
