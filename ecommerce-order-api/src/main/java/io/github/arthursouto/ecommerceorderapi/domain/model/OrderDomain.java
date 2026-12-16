package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderDomain(
        UUID id,
        OrderStatus status,
        List<OrderItemDomain> items,
        Instant createdAt
) {

    public boolean isPending() {
        return status == OrderStatus.PENDING;
    }

    public OrderDomain withStatus(OrderStatus newStatus) {
        return new OrderDomain(id, newStatus, items, createdAt);
    }
}
