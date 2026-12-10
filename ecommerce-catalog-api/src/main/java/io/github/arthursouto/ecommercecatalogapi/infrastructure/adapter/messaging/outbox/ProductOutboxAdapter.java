package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

@Component
public class ProductOutboxAdapter implements ProductEventOutputPort {

    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    public ProductOutboxAdapter(OutboxRepository outboxRepository, JsonMapper jsonMapper) {
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void publishProductEvent(ProductEvent event) {

        String payload = jsonMapper.writeValueAsString(event);

        if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
            throw new BusinessRuleException("Product event is too large to be published");
        }

        outboxRepository.insert(
                OutboxDocument.pending(
                        event.eventId(),
                        event.sku(),
                        payload
                )
        );
    }
}
