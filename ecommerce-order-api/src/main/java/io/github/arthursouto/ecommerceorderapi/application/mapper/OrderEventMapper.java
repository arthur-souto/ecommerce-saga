package io.github.arthursouto.ecommerceorderapi.application.mapper;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderCreatedItem;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderEventMapper {

    private OrderEventMapper() {
    }

    public static OrderEvent toEvent(OrderDomain order, TypeOperation typeOperation) {
        List<OrderCreatedItem> items = order.items().stream()
                .map(OrderEventMapper::toEventItem)
                .toList();

        return new OrderEvent(UUID.randomUUID(), order.id(), Instant.now(), typeOperation, items);
    }

    private static OrderCreatedItem toEventItem(OrderItemDomain item) {
        return new OrderCreatedItem(item.productId(), item.quantity());
    }
}
