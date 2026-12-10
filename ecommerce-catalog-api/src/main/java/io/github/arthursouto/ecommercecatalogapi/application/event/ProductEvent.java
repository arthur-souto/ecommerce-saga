package io.github.arthursouto.ecommercecatalogapi.application.event;

import java.util.UUID;

public record ProductEvent(
        UUID eventId,
        UUID productId,
        String name,
        String sku,
        EventType eventType
) {
}
