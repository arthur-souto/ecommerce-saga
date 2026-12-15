package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderCreatedItem;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OrderOutboxAdapterTest {

    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Mock
    private OutboxRepository outboxRepository;

    private OrderOutboxAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new OrderOutboxAdapter(outboxRepository, jsonMapper);
    }

    @Test
    void storesEventAsPendingJson() {
        OrderEvent event = eventWithItems(1);

        adapter.publishOrderEvent(event);

        OutboxDocument document = insertedDocument();
        assertThat(document.id()).isEqualTo(event.eventId());
        assertThat(document.key()).isEqualTo(event.orderId().toString());
        assertThat(document.createdAt()).isNotNull();
        assertThat(document.publishedAt()).isNull();
        assertThat(document.attempts()).isZero();
        assertThat(document.failedAt()).isNull();
        assertThat(document.lastError()).isNull();
        assertThat(jsonMapper.readValue(document.payload(), OrderEvent.class)).isEqualTo(event);
    }

    @Test
    void acceptsPayloadWithinSizeLimit() {
        adapter.publishOrderEvent(eventWithItems(100));

        assertThat(insertedDocument().payload().getBytes(StandardCharsets.UTF_8).length)
                .isLessThanOrEqualTo(MAX_PAYLOAD_BYTES);
    }

    @Test
    void rejectsPayloadAboveSizeLimit() {
        OrderEvent event = eventWithItems(20_000);

        assertThat(jsonMapper.writeValueAsString(event).getBytes(StandardCharsets.UTF_8).length)
                .isGreaterThan(MAX_PAYLOAD_BYTES);
        assertThatThrownBy(() -> adapter.publishOrderEvent(event))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("too large");

        verifyNoInteractions(outboxRepository);
    }

    private OrderEvent eventWithItems(int count) {
        List<OrderCreatedItem> items = java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> new OrderCreatedItem(UUID.randomUUID(), 1))
                .toList();

        return new OrderEvent(UUID.randomUUID(), UUID.randomUUID(), Instant.now(), TypeOperation.ORDER_CREATED, items);
    }

    private OutboxDocument insertedDocument() {
        ArgumentCaptor<OutboxDocument> document = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outboxRepository).insert(document.capture());
        return document.getValue();
    }
}
