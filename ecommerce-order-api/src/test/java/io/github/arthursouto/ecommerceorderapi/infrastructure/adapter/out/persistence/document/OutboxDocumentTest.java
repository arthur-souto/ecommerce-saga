package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxDocumentTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void createsPendingDocument() {
        OutboxDocument document = OutboxDocument.pending(id, "order-1", "{}");

        assertThat(document.id()).isEqualTo(id);
        assertThat(document.key()).isEqualTo("order-1");
        assertThat(document.payload()).isEqualTo("{}");
        assertThat(document.createdAt()).isNotNull();
        assertThat(document.publishedAt()).isNull();
        assertThat(document.attempts()).isZero();
        assertThat(document.failedAt()).isNull();
        assertThat(document.lastError()).isNull();
    }

    @Test
    void defaultsNullAttemptsToZero() {
        OutboxDocument document = new OutboxDocument(id, "order-1", "{}", Instant.now(), null, null, null, null);

        assertThat(document.attempts()).isZero();
    }

    @Test
    void marksAsPublished() {
        OutboxDocument published = OutboxDocument.pending(id, "order-1", "{}").published();

        assertThat(published.publishedAt()).isNotNull();
        assertThat(published.failedAt()).isNull();
        assertThat(published.id()).isEqualTo(id);
    }

    @Test
    void countsFailedAttemptAndKeepsTheError() {
        OutboxDocument failed = OutboxDocument.pending(id, "order-1", "{}")
                .attemptFailed("first")
                .attemptFailed("second");

        assertThat(failed.attempts()).isEqualTo(2);
        assertThat(failed.lastError()).isEqualTo("second");
        assertThat(failed.publishedAt()).isNull();
        assertThat(failed.failedAt()).isNull();
    }

    @Test
    void marksAsDeadLettered() {
        OutboxDocument deadLettered = OutboxDocument.pending(id, "order-1", "{}")
                .attemptFailed("broker down")
                .deadLettered();

        assertThat(deadLettered.failedAt()).isNotNull();
        assertThat(deadLettered.publishedAt()).isNull();
        assertThat(deadLettered.attempts()).isEqualTo(1);
        assertThat(deadLettered.lastError()).isEqualTo("broker down");
    }

    @Test
    void marksAsBlocked() {
        OutboxDocument blocked = OutboxDocument.pending(id, "order-1", "{}").blocked();

        assertThat(blocked.failedAt()).isNotNull();
        assertThat(blocked.attempts()).isZero();
        assertThat(blocked.lastError()).contains("Blocked");
    }
}
