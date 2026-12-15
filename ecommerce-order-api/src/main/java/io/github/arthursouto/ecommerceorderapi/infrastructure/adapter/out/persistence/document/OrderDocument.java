package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Document(collection = "orders")
public record OrderDocument(
        @Id UUID id,
        OrderStatus status,
        List<OrderItemDocument> items,
        Instant createdAt
) {
}
