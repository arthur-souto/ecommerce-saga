package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document;

import io.github.arthursouto.ecommercestockapi.domain.model.ReservationStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Document(collection = "reservations")
public record ReservationDocument(
        @Id UUID id,
        @Indexed(unique = true)
        UUID orderId,
        ReservationStatus status,
        List<ReservationItemDocument> items,
        Instant createdAt
) {
}
