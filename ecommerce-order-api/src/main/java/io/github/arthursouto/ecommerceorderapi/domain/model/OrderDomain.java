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
}
