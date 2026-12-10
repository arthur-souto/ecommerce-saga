package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Product data")
public record ProductResponse(
        @Schema(description = "Product identifier")
        UUID id,

        @Schema(description = "Unique stock keeping unit", example = "KB-001")
        String sku,

        @Schema(description = "Product name", example = "Mechanical Keyboard")
        String name,

        @Schema(description = "Product description", example = "Tenkeyless, brown switches")
        String description,

        @Schema(description = "Unit price", example = "349.90")
        BigDecimal price
) {
}
