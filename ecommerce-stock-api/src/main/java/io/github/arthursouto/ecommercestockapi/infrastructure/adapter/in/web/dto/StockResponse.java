package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Stock data")
public record StockResponse(
        @Schema(description = "Stock identifier, same as the product identifier")
        UUID id,

        @Schema(description = "Product name", example = "Mechanical Keyboard")
        String name,

        @Schema(description = "Unique stock keeping unit", example = "KB-001")
        String sku,

        @Schema(description = "Units available to be reserved", example = "42")
        int available,

        @Schema(description = "Units reserved by pending orders", example = "7")
        int reserved,

        @Schema(description = "Whether the stock is active", example = "true")
        boolean active
) {
}
