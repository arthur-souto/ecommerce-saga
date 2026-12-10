package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Data required to create a product")
public record CreateProductRequest(
        @Schema(description = "Unique stock keeping unit", example = "KB-001")
        @NotBlank
        @Size(max = 64)
        String sku,

        @Schema(description = "Product name", example = "Mechanical Keyboard")
        @NotBlank
        @Size(max = 200)
        String name,

        @Schema(description = "Product description", example = "Tenkeyless, brown switches")
        String description,

        @Schema(description = "Unit price", example = "349.90")
        @NotNull
        @PositiveOrZero
        BigDecimal price
) {
}
