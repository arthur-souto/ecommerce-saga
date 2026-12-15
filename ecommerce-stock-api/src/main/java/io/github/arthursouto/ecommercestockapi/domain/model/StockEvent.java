package io.github.arthursouto.ecommercestockapi.domain.model;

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

    public static StockEvent reserved(UUID orderId) {
        return new StockEvent(UUID.randomUUID(), orderId, Instant.now(), StockEventType.STOCK_RESERVED, null, List.of());
    }

    public static StockEvent rejected(UUID orderId, StockRejectionReason reason, List<UnavailableItem> unavailableItems) {
        return new StockEvent(UUID.randomUUID(), orderId, Instant.now(), StockEventType.STOCK_REJECTED, reason, unavailableItems);
    }
}
