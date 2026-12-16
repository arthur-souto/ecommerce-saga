package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockEvent;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

@Component
public class StockOutboxAdapter implements StockEventOutputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockOutboxAdapter.class);
    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    public StockOutboxAdapter(OutboxRepository outboxRepository, JsonMapper jsonMapper) {
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void publishStockEvent(StockEvent event) {
        String payload = jsonMapper.writeValueAsString(event);

        int payloadSize = payload.getBytes(StandardCharsets.UTF_8).length;

        if (payloadSize > MAX_PAYLOAD_BYTES) {
            throw new BusinessRuleException(
                    "Stock event %s is too large to be published (%d bytes)"
                            .formatted(event.eventId(), payloadSize));
        }

        outboxRepository.insert(
                OutboxDocument.pending(
                        event.eventId(),
                        event.orderId().toString(),
                        payload
                )
        );

        LOGGER.info("Stock event saved to outbox: eventId={}, orderId={}, type={}, payloadBytes={}",
                event.eventId(), event.orderId(), event.typeOperation(), payloadSize);
    }
}
