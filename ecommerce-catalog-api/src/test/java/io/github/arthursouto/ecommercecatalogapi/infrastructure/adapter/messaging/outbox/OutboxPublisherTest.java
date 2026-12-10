package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.apache.kafka.common.InvalidRecordException;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    private static final String TOPIC = "product-events";
    private static final String DLQ_TOPIC = "product-events-dlq";
    private static final int MAX_ATTEMPTS = 3;

    private final OutboxDocument first = pending("KB-001", "{\"n\":1}", 0);
    private final OutboxDocument second = pending("KB-002", "{\"n\":2}", 0);
    private final OutboxDocument lastAttempt = pending("KB-003", "{\"n\":3}", MAX_ATTEMPTS - 1);

    @Mock
    private OutboxRepository outbox;

    @Mock
    private KafkaTemplate<String, String> kafka;

    private OutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new OutboxPublisher(outbox, kafka, TOPIC, DLQ_TOPIC, MAX_ATTEMPTS);
    }

    @Test
    void publishesPendingEventAndMarksItAsPublished() {
        givenPending(first);
        givenSendSucceeds(TOPIC, first);

        publisher.publishPending();

        OutboxDocument saved = savedDocument();
        assertThat(saved.id()).isEqualTo(first.id());
        assertThat(saved.createdAt()).isEqualTo(first.createdAt());
        assertThat(saved.publishedAt()).isNotNull();
        assertThat(saved.failedAt()).isNull();
    }

    @Test
    void countsAttemptAndStopsBatchWhenSendFails() {
        givenPending(first, second);
        givenSendFails(TOPIC, first);

        publisher.publishPending();

        OutboxDocument saved = savedDocument();
        assertThat(saved.attempts()).isEqualTo(1);
        assertThat(saved.lastError()).contains("broker down");
        assertThat(saved.publishedAt()).isNull();
        assertThat(saved.failedAt()).isNull();
        verify(kafka, never()).send(eq(DLQ_TOPIC), any(), any());
        verify(kafka, never()).send(TOPIC, second.key(), second.payload());
    }

    @Test
    void sendsToDlqOnLastAttemptAndContinuesBatch() {
        givenPending(lastAttempt, second);
        givenSendFails(TOPIC, lastAttempt);
        givenSendSucceeds(DLQ_TOPIC, lastAttempt);
        givenSendSucceeds(TOPIC, second);

        publisher.publishPending();

        ArgumentCaptor<OutboxDocument> saved = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outbox, times(2)).save(saved.capture());
        OutboxDocument deadLettered = saved.getAllValues().get(0);
        assertThat(deadLettered.id()).isEqualTo(lastAttempt.id());
        assertThat(deadLettered.attempts()).isEqualTo(MAX_ATTEMPTS);
        assertThat(deadLettered.failedAt()).isNotNull();
        assertThat(deadLettered.publishedAt()).isNull();
        assertThat(saved.getAllValues().get(1).publishedAt()).isNotNull();
    }

    @Test
    void keepsEventPendingWhenDlqAlsoFails() {
        givenPending(lastAttempt, second);
        givenSendFails(TOPIC, lastAttempt);
        givenSendFails(DLQ_TOPIC, lastAttempt);

        publisher.publishPending();

        OutboxDocument saved = savedDocument();
        assertThat(saved.attempts()).isEqualTo(MAX_ATTEMPTS);
        assertThat(saved.failedAt()).isNull();
        assertThat(saved.publishedAt()).isNull();
        verify(kafka, never()).send(TOPIC, second.key(), second.payload());
    }

    @Test
    void holdsEventWhenSameKeyHasFailedBeforeAndContinuesBatch() {
        givenPending(first, second);
        when(outbox.existsByKeyAndFailedAtIsNotNull(first.key())).thenReturn(true);
        givenSendSucceeds(TOPIC, second);

        publisher.publishPending();

        ArgumentCaptor<OutboxDocument> saved = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outbox, times(2)).save(saved.capture());
        OutboxDocument held = saved.getAllValues().get(0);
        assertThat(held.id()).isEqualTo(first.id());
        assertThat(held.attempts()).isZero();
        assertThat(held.failedAt()).isNotNull();
        assertThat(held.publishedAt()).isNull();
        assertThat(held.lastError()).contains("Blocked");
        assertThat(saved.getAllValues().get(1).publishedAt()).isNotNull();
        verify(kafka, never()).send(TOPIC, first.key(), first.payload());
    }

    @ParameterizedTest
    @MethodSource("contentRejections")
    void marksAsFailedAndContinuesWhenDlqRejectsTheContent(RuntimeException rejection) {
        givenPending(lastAttempt, second);
        givenSendFails(TOPIC, lastAttempt);
        when(kafka.send(DLQ_TOPIC, lastAttempt.key(), lastAttempt.payload()))
                .thenReturn(CompletableFuture.failedFuture(rejection));
        givenSendSucceeds(TOPIC, second);

        publisher.publishPending();

        ArgumentCaptor<OutboxDocument> saved = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outbox, times(2)).save(saved.capture());
        assertThat(saved.getAllValues().get(0).failedAt()).isNotNull();
        assertThat(saved.getAllValues().get(0).publishedAt()).isNull();
        assertThat(saved.getAllValues().get(1).publishedAt()).isNotNull();
    }

    private static Stream<RuntimeException> contentRejections() {
        return Stream.of(
                new RecordTooLargeException("too large"),
                new InvalidRecordException("invalid record"),
                new KafkaException("wrapped", new RecordTooLargeException("too large")));
    }

    @Test
    void doesNothingWhenThereIsNoPendingEvent() {
        givenPending();

        publisher.publishPending();

        verifyNoInteractions(kafka);
    }

    private void givenPending(OutboxDocument... documents) {
        when(outbox.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of(documents));
    }

    private void givenSendSucceeds(String topic, OutboxDocument document) {
        when(kafka.send(topic, document.key(), document.payload()))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    private void givenSendFails(String topic, OutboxDocument document) {
        when(kafka.send(topic, document.key(), document.payload()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));
    }

    private OutboxDocument savedDocument() {
        ArgumentCaptor<OutboxDocument> saved = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outbox).save(saved.capture());
        return saved.getValue();
    }

    private static OutboxDocument pending(String key, String payload, int attempts) {
        return new OutboxDocument(UUID.randomUUID(), key, payload, Instant.now(), null, attempts, null, null);
    }
}
