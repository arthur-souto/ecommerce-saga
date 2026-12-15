package io.github.arthursouto.ecommercestockapi.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderEventDomain(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        OrderEventType typeOperation,
        List<OrderEventItemDomain> items
) {
}
