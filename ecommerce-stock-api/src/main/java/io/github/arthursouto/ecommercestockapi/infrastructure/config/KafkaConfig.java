package io.github.arthursouto.ecommercestockapi.infrastructure.config;

import io.github.arthursouto.ecommercestockapi.domain.exceptions.InvalidEventException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;

@Configuration
public class KafkaConfig {

    private static final long RETRY_INTERVAL_MILLIS = 1000L;
    private static final long MAX_RETRIES = 3;
    private static final int ANY_PARTITION = -1;

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                     @Value("${app.kafka.topics.order-events.name}") String orderEvents,
                                     @Value("${app.kafka.topics.order-events.dlq-name}") String orderEventsDlq,
                                     @Value("${app.kafka.topics.product-events.name}") String productEvents,
                                     @Value("${app.kafka.topics.product-events.dlq-name}") String productEventsDlq) {
        Map<String, String> dlqByTopic = Map.of(
                orderEvents, orderEventsDlq,
                productEvents, productEventsDlq);

        var handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(kafkaTemplate,
                        (record, exception) -> deadLetterDestination(dlqByTopic, record.topic())),
                new FixedBackOff(RETRY_INTERVAL_MILLIS, MAX_RETRIES));

        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }

    static TopicPartition deadLetterDestination(Map<String, String> dlqByTopic, String sourceTopic) {
        return new TopicPartition(dlqByTopic.get(sourceTopic), ANY_PARTITION);
    }
}
