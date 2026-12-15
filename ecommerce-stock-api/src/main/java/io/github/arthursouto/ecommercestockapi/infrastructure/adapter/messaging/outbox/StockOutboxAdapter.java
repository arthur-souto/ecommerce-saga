package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockEvent;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

@Component
public class StockOutboxAdapter implements StockEventOutputPort {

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

        if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
            throw new BusinessRuleException("Stock event is too large to be published");
        }

        outboxRepository.insert(
                OutboxDocument.pending(
                        event.eventId(),
                        event.orderId().toString(),
                        payload
                )
        );
    }
}
