package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

@Component
public class OrderOutboxAdapter implements OrderEventOutputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderOutboxAdapter.class);
    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    public OrderOutboxAdapter(OutboxRepository outboxRepository, JsonMapper jsonMapper) {
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void publishOrderEvent(OrderEvent event) {
        String payload = jsonMapper.writeValueAsString(event);
        int payloadSize = payload.getBytes(StandardCharsets.UTF_8).length;

        if (payloadSize > MAX_PAYLOAD_BYTES) {
            throw new BusinessRuleException(
                    "Order event %s is too large to be published (%d bytes)"
                            .formatted(event.eventId(), payloadSize));
        }

        outboxRepository.insert(
                OutboxDocument.pending(
                        event.eventId(),
                        event.orderId().toString(),
                        payload
                )
        );

        LOGGER.info("Order event saved to outbox: eventId={}, orderId={}, type={}, payloadBytes={}",
                event.eventId(), event.orderId(), event.typeOperation(), payloadSize);
    }
}
