package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Order data")
public record OrderResponse(
        @Schema(description = "Order identifier")
        UUID id,

        @Schema(description = "Order status", example = "PENDING")
        OrderStatus status,

        @Schema(description = "Items of the order")
        List<OrderItemResponse> items,

        @Schema(description = "Creation instant")
        Instant createdAt
) {
}
