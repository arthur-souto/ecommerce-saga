package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaConfigTest {

    @Test
    void sendsFailedRecordToTheStockEventsDlq() {
        assertThat(KafkaConfig.deadLetterDestination("stock-events-dlq"))
                .isEqualTo(new TopicPartition("stock-events-dlq", -1));
    }
}
