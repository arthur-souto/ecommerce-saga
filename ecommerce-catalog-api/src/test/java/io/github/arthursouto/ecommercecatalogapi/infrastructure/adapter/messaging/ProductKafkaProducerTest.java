package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductKafkaProducerTest {

    private static final String TOPIC = "product-events";

    private final ProductEvent event = new ProductEvent(
            UUID.randomUUID(), UUID.randomUUID(), "Keyboard", "KB-001", EventType.PRODUCT_CREATED);

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private ProductKafkaProducer producer;

    @BeforeEach
    void setUp() {
        producer = new ProductKafkaProducer(kafkaTemplate, TOPIC);
    }

    @Test
    void sendsEventToTopicUsingSkuAsKey() {
        RecordMetadata metadata = new RecordMetadata(new TopicPartition(TOPIC, 1), 0, 0, 0, 0, 0);
        SendResult<String, Object> result = new SendResult<>(null, metadata);
        when(kafkaTemplate.send(TOPIC, "KB-001", event)).thenReturn(CompletableFuture.completedFuture(result));

        producer.publishProductEvent(event);

        verify(kafkaTemplate).send(TOPIC, "KB-001", event);
    }

    @Test
    void doesNotPropagateAsynchronousSendFailure() {
        when(kafkaTemplate.send(TOPIC, "KB-001", event))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        assertThatCode(() -> producer.publishProductEvent(event)).doesNotThrowAnyException();
    }
}
