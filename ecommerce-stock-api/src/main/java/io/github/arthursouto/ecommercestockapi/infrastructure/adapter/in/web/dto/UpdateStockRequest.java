package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(description = "Fields to change on a stock")
public record UpdateStockRequest(
        @Schema(description = "Units available to be reserved", example = "100")
        @NotNull
        @PositiveOrZero
        Integer available
) {
}
