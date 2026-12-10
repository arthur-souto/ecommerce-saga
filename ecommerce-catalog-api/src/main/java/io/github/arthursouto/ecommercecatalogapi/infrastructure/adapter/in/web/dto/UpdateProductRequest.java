package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Fields to change on a product. Omitted fields keep their current value")
public record UpdateProductRequest(
        @Schema(description = "Product name", example = "Mechanical Keyboard")
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        @Size(max = 200)
        String name,

        @Schema(description = "Product description", example = "Tenkeyless, red switches")
        String description,

        @Schema(description = "Unit price", example = "329.90")
        @PositiveOrZero
        BigDecimal price
) {
}
