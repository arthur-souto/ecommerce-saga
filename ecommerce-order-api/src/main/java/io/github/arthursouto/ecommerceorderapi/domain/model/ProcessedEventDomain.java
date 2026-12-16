package io.github.arthursouto.ecommerceorderapi.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ProcessedEventDomain(
        UUID eventId,
        Instant processedAt
) {
}
