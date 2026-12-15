package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommercestockapi.application.port.in.StockListenerInputPort;
import tools.jackson.core.JacksonException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.InvalidEventException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class StockCatalogListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockCatalogListener.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final StockListenerInputPort stockListenerInputPort;

    public StockCatalogListener(StockListenerInputPort stockListenerInputPort) {
        this.stockListenerInputPort = stockListenerInputPort;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.product-events.name}",
            groupId = "${app.kafka.consumer-groups.stock-listener}"
    )
    public void listen(String message) {
        LOGGER.info("Received message from Kafka-Catalog-Context: {}", message);
        stockListenerInputPort.listen(parse(message));
    }

    private ProductEventDomain parse(String message) {
        try {
            return OBJECT_MAPPER.readValue(message, ProductEventDomain.class);
        } catch (JacksonException e) {
            throw new InvalidEventException("Failed to parse event message: " + message);
        }
    }
}
