package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxCleanupJobTest {

    private static final Duration RETENTION = Duration.ofDays(7);

    @Mock
    private OutboxRepository outbox;

    @Test
    void removesEventsPublishedBeforeRetentionPeriod() {
        Instant before = Instant.now().minus(RETENTION);

        new OutboxCleanupJob(outbox, RETENTION).removePublishedEvents();

        ArgumentCaptor<Instant> cutoff = ArgumentCaptor.forClass(Instant.class);
        verify(outbox).deleteByPublishedAtBefore(cutoff.capture());
        assertThat(cutoff.getValue()).isBetween(before, Instant.now().minus(RETENTION));
    }
}
