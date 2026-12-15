package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderItemRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderItemResponse;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;

public final class OrderWebMapper {

    private OrderWebMapper() {
    }

    public static CreateOrderCommand toCommand(CreateOrderRequest request) {
        return new CreateOrderCommand(
                request.items().stream()
                        .map(OrderWebMapper::toItemCommand)
                        .toList()
        );
    }

    public static OrderResponse toResponse(OrderDomain domain) {
        return new OrderResponse(
                domain.id(),
                domain.status(),
                domain.items().stream()
                        .map(OrderWebMapper::toItemResponse)
                        .toList(),
                domain.createdAt()
        );
    }

    private static CreateOrderItemCommand toItemCommand(CreateOrderItemRequest item) {
        return new CreateOrderItemCommand(item.productId(), item.quantity());
    }

    private static OrderItemResponse toItemResponse(OrderItemDomain item) {
        return new OrderItemResponse(item.productId(), item.quantity());
    }
}
