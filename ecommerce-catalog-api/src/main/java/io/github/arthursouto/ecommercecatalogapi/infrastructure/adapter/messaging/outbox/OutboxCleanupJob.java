package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class OutboxCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleanupJob.class);

    private final OutboxRepository outbox;
    private final Duration retention;

    public OutboxCleanupJob(OutboxRepository outbox,
                            @Value("${app.outbox.cleanup.retention}") Duration retention) {
        this.outbox = outbox;
        this.retention = retention;
    }

    @Scheduled(fixedDelayString = "${app.outbox.cleanup.delay}")
    public void removePublishedEvents() {
        long removed = outbox.deleteByPublishedAtBefore(Instant.now().minus(retention));

        if (removed > 0) {
            log.info("Removed {} published events from the outbox", removed);
        }
    }
}
