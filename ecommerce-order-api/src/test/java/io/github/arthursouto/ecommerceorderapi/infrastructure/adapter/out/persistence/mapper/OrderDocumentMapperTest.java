package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderItemDocument;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderDocumentMapperTest {

    private final UUID id = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final Instant createdAt = Instant.now();
    private final OrderDomain domain = new OrderDomain(
            id, OrderStatus.PENDING, List.of(new OrderItemDomain(productId, 10)), createdAt);
    private final OrderDocument document = new OrderDocument(
            id, OrderStatus.PENDING, List.of(new OrderItemDocument(productId, 10)), createdAt);

    @Test
    void mapsDomainToDocument() {
        assertThat(OrderDocumentMapper.toDocument(domain)).isEqualTo(document);
    }

    @Test
    void mapsDocumentToDomain() {
        assertThat(OrderDocumentMapper.toDomain(document)).isEqualTo(domain);
    }

    @Test
    void keepsEveryItemWhenMappingBack() {
        UUID otherProduct = UUID.randomUUID();
        OrderDomain twoItems = new OrderDomain(id, OrderStatus.CONFIRMED,
                List.of(new OrderItemDomain(productId, 10), new OrderItemDomain(otherProduct, 1)), createdAt);

        assertThat(OrderDocumentMapper.toDomain(OrderDocumentMapper.toDocument(twoItems))).isEqualTo(twoItems);
    }
}
