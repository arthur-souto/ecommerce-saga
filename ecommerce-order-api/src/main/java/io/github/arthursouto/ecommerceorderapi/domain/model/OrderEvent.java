package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderEvent(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        TypeOperation typeOperation,
        List<OrderCreatedItem> items
) {
}
