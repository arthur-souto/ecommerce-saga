package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document;

import java.util.UUID;

public record OrderItemDocument(
        UUID productId,
        int quantity
) {
}
