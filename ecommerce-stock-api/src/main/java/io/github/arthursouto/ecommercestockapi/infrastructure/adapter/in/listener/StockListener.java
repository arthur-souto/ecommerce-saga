package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommercestockapi.application.usecase.StockListenerUseCase;
import tools.jackson.core.JacksonException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.InvalidEventException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class StockListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockListener.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final StockListenerUseCase stockListenerUseCase;

    public StockListener(StockListenerUseCase stockListenerUseCase) {
        this.stockListenerUseCase = stockListenerUseCase;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.product-events.name}",
            groupId = "${app.kafka.consumer-groups.stock-listener}"
    )
    public void listen(String message) {
        LOGGER.info("Received message from Kafka: {}", message);
        stockListenerUseCase.listen(parse(message));
    }

    private ProductEventDomain parse(String message) {
        try {
            return OBJECT_MAPPER.readValue(message, ProductEventDomain.class);
        } catch (JacksonException e) {
            throw new InvalidEventException("Failed to parse event message: " + message);
        }
    }
}
