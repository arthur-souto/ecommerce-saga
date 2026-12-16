package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final long RETRY_INTERVAL_MILLIS = 1000L;
    private static final long MAX_RETRIES = 3;
    private static final int ANY_PARTITION = -1;

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                     @Value("${app.kafka.topics.stock-events.dlq-name}") String stockEventsDlq) {
        var handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(kafkaTemplate,
                        (record, exception) -> deadLetterDestination(stockEventsDlq)),
                new FixedBackOff(RETRY_INTERVAL_MILLIS, MAX_RETRIES));

        handler.addNotRetryableExceptions(BusinessRuleException.class);
        return handler;
    }

    static TopicPartition deadLetterDestination(String dlqTopic) {
        return new TopicPartition(dlqTopic, ANY_PARTITION);
    }
}
