package io.github.arthursouto.ecommercestockapi.domain.model;

import java.util.UUID;

public record ProductEventDomain(
        UUID eventId,
        UUID productId,
        String name,
        String sku,
        ProductEventType eventType
) {
}
