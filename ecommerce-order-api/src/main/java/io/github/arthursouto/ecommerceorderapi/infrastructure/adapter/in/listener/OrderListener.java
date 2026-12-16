package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class OrderListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderListener.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final OrderListenerInputPort orderListenerInputPort;

    public OrderListener(OrderListenerInputPort orderListenerInputPort) {
        this.orderListenerInputPort = orderListenerInputPort;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.stock-events.name}",
            groupId = "${app.kafka.consumer-groups.order-listener}"
    )
    public void listen(String message) {
        LOGGER.info("Received message from Kafka {}", message);
        orderListenerInputPort.listen(parse(message));
    }

    private StockEvent parse(String message) {
        try {
            return OBJECT_MAPPER.readValue(message, StockEvent.class);
        } catch (JacksonException e) {
            throw new BusinessRuleException("Failed to parse event message: " + message);
        }
    }
}
