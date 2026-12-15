package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.util.UUID;

public record OrderItemDomain(
        UUID productId,
        int quantity
) {
}
