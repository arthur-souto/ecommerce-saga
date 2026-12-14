package io.github.arthursouto.ecommercestockapi.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReservationDomain(
        UUID id,
        UUID orderId,
        ReservationStatus status,
        List<ReservationItemDomain> items,
        Instant createdAt
) {
}
