package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.util.UUID;

public record OrderCreatedItem(
        UUID productId,
        int quantity
) {
}
