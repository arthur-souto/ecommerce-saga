package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document;

import java.util.UUID;

public record ReservationItemDocument(
        UUID productId,
        int quantity
) {
}
