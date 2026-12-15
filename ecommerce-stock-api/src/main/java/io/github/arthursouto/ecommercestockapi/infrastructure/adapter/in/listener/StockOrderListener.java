package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommercestockapi.application.port.in.ProcessOrderInputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.InvalidEventException;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class StockOrderListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockOrderListener.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ProcessOrderInputPort processOrderInputPort;

    public StockOrderListener(ProcessOrderInputPort processOrderInputPort) {
        this.processOrderInputPort = processOrderInputPort;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.order-events.name}",
            groupId = "${app.kafka.consumer-groups.stock-order-listener}"
    )
    public void listenOrder(String message) {
        LOGGER.info("Received message from Kafka-Order-Context: {}", message);
        processOrderInputPort.processOrder(parse(message));
    }

    private OrderEventDomain parse(String message) {
        try {
            return OBJECT_MAPPER.readValue(message, OrderEventDomain.class);
        } catch (JacksonException e) {
            throw new InvalidEventException("Failed to parse event message: " + message);
        }
    }
}
