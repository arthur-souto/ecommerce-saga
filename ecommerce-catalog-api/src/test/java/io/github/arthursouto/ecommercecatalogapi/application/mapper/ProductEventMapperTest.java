package io.github.arthursouto.ecommercecatalogapi.application.mapper;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductEventMapperTest {

    private final ProductDomain product =
            new ProductDomain(UUID.randomUUID(), "KB-001", "Keyboard", "Brown switches", BigDecimal.TEN);

    @ParameterizedTest
    @EnumSource(EventType.class)
    void mapsProductToEvent(EventType eventType) {
        ProductEvent event = ProductEventMapper.toEvent(product, eventType);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.productId()).isEqualTo(product.id());
        assertThat(event.sku()).isEqualTo("KB-001");
        assertThat(event.name()).isEqualTo("Keyboard");
        assertThat(event.eventType()).isEqualTo(eventType);
    }

    @Test
    void generatesDistinctIdForEachEvent() {
        ProductEvent first = ProductEventMapper.toEvent(product, EventType.PRODUCT_UPDATED);
        ProductEvent second = ProductEventMapper.toEvent(product, EventType.PRODUCT_UPDATED);

        assertThat(first.eventId()).isNotEqualTo(second.eventId());
    }
}
