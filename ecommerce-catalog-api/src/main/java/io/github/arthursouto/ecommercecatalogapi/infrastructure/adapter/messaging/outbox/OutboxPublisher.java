package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.apache.kafka.common.InvalidRecordException;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;
    private final String dlqTopic;
    private final int maxAttempts;

    public OutboxPublisher(OutboxRepository outbox,
                           KafkaTemplate<String, String> kafka,
                           @Value("${app.kafka.topics.product-events.name}") String topic,
                           @Value("${app.kafka.topics.product-events.dlq-name}") String dlqTopic,
                           @Value("${app.outbox.max-attempts}") int maxAttempts) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.topic = topic;
        this.dlqTopic = dlqTopic;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${app.outbox.publish-delay}")
    public void publishPending() {
        for (OutboxDocument e : outbox.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByCreatedAtAsc()) {
            if(outbox.existsByKeyAndFailedAtIsNotNull(e.key())) {
                outbox.save(e.blocked());
                log.warn("Event blocked by a previous failed event: eventId={}, key={}", e.id(), e.key());
                continue;
            }

            if (!publish(e)) {
                return;
            }
        }
    }

    private boolean publish(OutboxDocument event) {
        try {
            send(topic, event);
            outbox.save(event.published());
            log.info("Event published: eventId={}, key={}, topic={}", event.id(), event.key(), topic);
            return true;
        } catch (Exception ex) {
            return handleFailure(event.attemptFailed(rootCause(ex)), ex);
        }
    }

    private static String rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.toString();
    }

    private boolean handleFailure(OutboxDocument event, Exception cause) {
        log.error("Failed to publish event: eventId={}, key={}, attempt={}",
                event.id(), event.key(), event.attempts(), cause);

        if (event.attempts() >= maxAttempts) {
            try {
                send(dlqTopic, event);
                outbox.save(event.deadLettered());
                log.warn("Event sent to DLQ: eventId={}, key={}, topic={}", event.id(), event.key(), dlqTopic);
                return true;
            } catch (Exception ex) {
                log.error("Failed to send event to DLQ: eventId={}, key={}", event.id(), event.key(), ex);

                if (isRejectedByContent(ex)) {
                    outbox.save(event.deadLettered());
                    return true;
                }
            }
        }

        outbox.save(event);
        return false;
    }


    private void send(String destination, OutboxDocument event) throws Exception {
        kafka.send(destination, event.key(), event.payload()).get(10, TimeUnit.SECONDS);
    }

    private static boolean isRejectedByContent(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof RecordTooLargeException || cause instanceof InvalidRecordException) {
                return true;
            }
        }
        return false;
    }
}