package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic orderTopic(
            @Value("${app.kafka.topics.order-events.name}") String topic,
            @Value("${app.kafka.topics.order-events.replication-factor}") int replicas,
            @Value("${app.kafka.topics.order-events.partitions}") int partitions) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }

    @Bean
    public NewTopic orderDlqTopic(
            @Value("${app.kafka.topics.order-events.dlq-name}") String topic,
            @Value("${app.kafka.topics.order-events.replication-factor}") int replicas,
            @Value("${app.kafka.topics.order-events.partitions}") int partitions) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }
}
