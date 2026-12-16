package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StockEvent(
        UUID eventId,
        UUID orderId,
        Instant occurredAt,
        StockEventType typeOperation,
        StockRejectionReason reason,
        List<UnavailableItem> unavailableItems
) {
}
