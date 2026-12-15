package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderItemDocument;

public final class OrderDocumentMapper {

    private OrderDocumentMapper() {
    }

    public static OrderDocument toDocument(OrderDomain domain) {
        return new OrderDocument(
                domain.id(),
                domain.status(),
                domain.items().stream()
                        .map(item -> new OrderItemDocument(item.productId(), item.quantity()))
                        .toList(),
                domain.createdAt()
        );
    }

    public static OrderDomain toDomain(OrderDocument document) {
        return new OrderDomain(
                document.id(),
                document.status(),
                document.items().stream()
                        .map(item -> new OrderItemDomain(item.productId(), item.quantity()))
                        .toList(),
                document.createdAt()
        );
    }
}
