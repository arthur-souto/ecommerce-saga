package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "processed_events")
public record ProcessedEventDocument(
        @Id UUID eventId,
        Instant processedAt
) {
}
