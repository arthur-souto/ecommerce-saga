package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ProductOutboxAdapterTest {

    private static final int MAX_PAYLOAD_BYTES = 900_000;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Mock
    private OutboxRepository outboxRepository;

    private ProductOutboxAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ProductOutboxAdapter(outboxRepository, jsonMapper);
    }

    @Test
    void storesEventAsPendingJson() {
        ProductEvent event = eventNamed("Keyboard");

        adapter.publishProductEvent(event);

        OutboxDocument document = insertedDocument();
        assertThat(document.id()).isEqualTo(event.eventId());
        assertThat(document.key()).isEqualTo("KB-001");
        assertThat(document.createdAt()).isNotNull();
        assertThat(document.publishedAt()).isNull();
        assertThat(document.attempts()).isZero();
        assertThat(document.failedAt()).isNull();
        assertThat(document.lastError()).isNull();
        assertThat(jsonMapper.readValue(document.payload(), ProductEvent.class)).isEqualTo(event);
    }

    @Test
    void acceptsPayloadAtSizeLimit() {
        adapter.publishProductEvent(eventNamed("a".repeat(MAX_PAYLOAD_BYTES - emptyNamePayloadBytes())));

        assertThat(insertedDocument().payload().getBytes(StandardCharsets.UTF_8)).hasSize(MAX_PAYLOAD_BYTES);
    }

    @Test
    void rejectsPayloadAboveSizeLimit() {
        ProductEvent event = eventNamed("a".repeat(MAX_PAYLOAD_BYTES - emptyNamePayloadBytes() + 1));

        assertThatThrownBy(() -> adapter.publishProductEvent(event))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("too large");

        verifyNoInteractions(outboxRepository);
    }

    @Test
    void measuresPayloadInBytesInsteadOfCharacters() {
        ProductEvent event = eventNamed("é".repeat(MAX_PAYLOAD_BYTES / 2));

        assertThat(jsonMapper.writeValueAsString(event)).hasSizeLessThan(MAX_PAYLOAD_BYTES);
        assertThatThrownBy(() -> adapter.publishProductEvent(event))
                .isInstanceOf(BusinessRuleException.class);

        verifyNoInteractions(outboxRepository);
    }

    private ProductEvent eventNamed(String name) {
        return new ProductEvent(
                UUID.randomUUID(), UUID.randomUUID(), name, "KB-001", EventType.PRODUCT_CREATED);
    }

    private int emptyNamePayloadBytes() {
        return jsonMapper.writeValueAsString(eventNamed("")).getBytes(StandardCharsets.UTF_8).length;
    }

    private OutboxDocument insertedDocument() {
        ArgumentCaptor<OutboxDocument> document = ArgumentCaptor.forClass(OutboxDocument.class);
        verify(outboxRepository).insert(document.capture());
        return document.getValue();
    }
}
