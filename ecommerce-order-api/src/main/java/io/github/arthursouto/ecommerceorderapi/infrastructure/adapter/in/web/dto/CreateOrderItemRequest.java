package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

@Schema(description = "Item of an order")
public record CreateOrderItemRequest(
        @Schema(description = "Product identifier", example = "7d1e4f2a-8c3b-4e6d-a5f9-1b2c3d4e5f60")
        @NotNull
        UUID productId,

        @Schema(description = "Requested quantity", example = "10")
        @Positive
        int quantity
) {
}
