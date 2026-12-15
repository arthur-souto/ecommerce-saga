package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercestockapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockEvent;
import io.github.arthursouto.ecommercestockapi.domain.model.StockRejectionReason;
import io.github.arthursouto.ecommercestockapi.domain.model.UnavailableItem;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StockOutboxAdapterTest {

    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Mock
    private OutboxRepository outboxRepository;

    private StockOutboxAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new StockOutboxAdapter(outboxRepository, jsonMapper);
    }

    @Test
    void storesReservedEventAsPendingJson() {
        StockEvent event = StockEvent.reserved(UUID.randomUUID());

        adapter.publishStockEvent(event);

        OutboxDocument document = insertedDocument();
        assertThat(document.id()).isEqualTo(event.eventId());
        assertThat(document.key()).isEqualTo(event.orderId().toString());
        assertThat(document.createdAt()).isNotNull();
        assertThat(document.publishedAt()).isNull();
        assertThat(document.attempts()).isZero();
        assertThat(document.failedAt()).isNull();
        assertThat(document.lastError()).isNull();
        assertThat(jsonMapper.readValue(document.payload(), StockEvent.class)).isEqualTo(event);
    }

    @Test
    void storesRejectedEventWithReasonAndItems() {
        StockEvent event = StockEvent.rejected(
                UUID.randomUUID(),
                StockRejectionReason.INSUFFICIENT_STOCK,
                List.of(new UnavailableItem(UUID.randomUUID(), 10, 3))
        );

        adapter.publishStockEvent(event);

        assertThat(jsonMapper.readValue(insertedDocument().payload(), StockEvent.class)).isEqualTo(event);
    }

    @Test
    void rejectsPayloadAboveSizeLimit() {
        StockEvent event = rejectedWithItems(20_000);

        assertThat(jsonMapper.writeValueAsString(event).getBytes(StandardCharsets.UTF_8).length)
                .isGreaterThan(MAX_PAYLOAD_BYTES);
        assertThatThrownBy(() -> adapter.publishStockEvent(event))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("too large");

        verifyNoInteractions(outboxRepository);
    }

    private StockEvent rejectedWithItems(int count) {
        List<UnavailableItem> items = IntStream.range(0, count)
                .mapToObj(i -> new UnavailableItem(UUID.randomUUID(), 1, 0))
                .toList();

        return StockEvent.rejected(UUID.randomUUID(), StockRejectionReason.INSUFFICIENT_STOCK, items);
    }

    private OutboxDocument insertedDocument() {
        ArgumentCaptor<OutboxDocument> document = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outboxRepository).insert(document.capture());
        return document.getValue();
    }
}
