package io.github.arthursouto.ecommercestockapi.domain.model;

import java.util.UUID;

public record ReservationItemDomain(
        UUID productId,
        int quantity
) {
}
