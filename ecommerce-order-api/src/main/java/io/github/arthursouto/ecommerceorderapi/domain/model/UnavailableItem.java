package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.util.UUID;

public record UnavailableItem(
        UUID productId,
        int request,
        int available
) {
}
