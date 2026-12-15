package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

@Schema(description = "Data required to create an order")
public record CreateOrderRequest(
        @Schema(description = "Items of the order")
        @NotEmpty
        List<@Valid CreateOrderItemRequest> items
) {
}
