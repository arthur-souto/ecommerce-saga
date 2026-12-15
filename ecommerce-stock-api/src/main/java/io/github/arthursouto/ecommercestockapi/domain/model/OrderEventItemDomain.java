package io.github.arthursouto.ecommercestockapi.domain.model;

import java.util.UUID;

public record OrderEventItemDomain(
        UUID productId,
        int quantity
) {
}
