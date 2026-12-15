package io.github.arthursouto.ecommerceorderapi.application.command;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record CreateOrderItemCommand(
        @NotNull
        UUID productId,
        @Positive
        int quantity
) {
}
