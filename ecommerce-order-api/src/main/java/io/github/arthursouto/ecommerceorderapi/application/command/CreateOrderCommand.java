package io.github.arthursouto.ecommerceorderapi.application.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateOrderCommand(
        @NotEmpty
        List<@Valid CreateOrderItemCommand> items
) {
}
