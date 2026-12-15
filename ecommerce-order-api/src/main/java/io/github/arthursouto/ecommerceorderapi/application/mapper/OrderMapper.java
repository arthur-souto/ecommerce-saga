package io.github.arthursouto.ecommerceorderapi.application.mapper;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderDomain toDomain(CreateOrderCommand command) {
        List<OrderItemDomain> items = command.items().stream()
                .map(OrderMapper::toItemDomain)
                .toList();

        return new OrderDomain(UUID.randomUUID(), OrderStatus.PENDING, items, Instant.now());
    }

    private static OrderItemDomain toItemDomain(CreateOrderItemCommand item) {
        return new OrderItemDomain(item.productId(), item.quantity());
    }
}
