package io.github.arthursouto.ecommercestockapi.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ProcessedEventDomain(
        UUID eventId,
        Instant processedAt
) {
}
