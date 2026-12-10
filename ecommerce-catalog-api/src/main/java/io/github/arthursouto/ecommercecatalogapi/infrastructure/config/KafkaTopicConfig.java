package io.github.arthursouto.ecommercecatalogapi.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic productTopic(
            @Value("${app.kafka.topics.product-events.name}") String topic,
            @Value("${app.kafka.topics.product-events.replication-factor}") int replicas,
            @Value("${app.kafka.topics.product-events.partitions}") int partitions) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }


    @Bean
    public NewTopic productDlqTopic(
            @Value("${app.kafka.topics.product-events.dlq-name}") String topic,
            @Value("${app.kafka.topics.product-events.replication-factor}") int replicas,
            @Value("${app.kafka.topics.product-events.partitions}") int partitions) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }
}
