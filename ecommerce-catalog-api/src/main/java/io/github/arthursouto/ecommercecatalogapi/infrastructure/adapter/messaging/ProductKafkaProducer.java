package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging;

import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ProductKafkaProducer implements ProductEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ProductKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public ProductKafkaProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.product-events.name}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publishProductEvent(ProductEvent event) {
        log.info("Publishing product event, event type: {}, event id: {} to Kafka: {}", event.eventType(), event.eventId(), event);

        kafkaTemplate.send(topic,  event.sku(), event).whenComplete(
                (result, error) -> {
                    if (error != null) {
                        log.error("Failed to publish product {}", event.sku(), error);
                    } else {
                        log.info("Product {} published to partition {}",
                                event.sku(), result.getRecordMetadata().partition());
                    }
                }
        );
    }
}
