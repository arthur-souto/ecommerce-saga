package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "outbox")
@CompoundIndex(name = "outbox_pending_idx", def = "{'publishedAt': 1, 'failedAt': 1, 'createdAt': 1}")
public record OutboxDocument(
        @Id UUID id,
        @Indexed
        String key,
        String payload,
        Instant createdAt,
        Instant publishedAt,
        Integer attempts,
        Instant failedAt,
        String lastError
) {

    public OutboxDocument {
        attempts = attempts == null ? 0 : attempts;
    }

    public static OutboxDocument pending(UUID id, String key, String payload) {
        return new OutboxDocument(id, key, payload, Instant.now(), null, 0, null, null);
    }

    public OutboxDocument published() {
        return new OutboxDocument(id, key, payload, createdAt, Instant.now(), attempts, null, lastError);
    }

    public OutboxDocument attemptFailed(String error) {
        return new OutboxDocument(id, key, payload, createdAt, null, attempts + 1, null, error);
    }

    public OutboxDocument deadLettered() {
        return new OutboxDocument(id, key, payload, createdAt, null, attempts, Instant.now(), lastError);
    }

    public OutboxDocument blocked() {
        return new OutboxDocument(id, key, payload, createdAt, null, attempts, Instant.now(),
                "Blocked by a previous failed event with the same key");
    }
}