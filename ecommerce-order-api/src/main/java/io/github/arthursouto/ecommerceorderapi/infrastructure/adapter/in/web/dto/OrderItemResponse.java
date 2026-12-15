package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Item of an order")
public record OrderItemResponse(
        @Schema(description = "Product identifier")
        UUID productId,

        @Schema(description = "Requested quantity", example = "10")
        int quantity
) {
}
