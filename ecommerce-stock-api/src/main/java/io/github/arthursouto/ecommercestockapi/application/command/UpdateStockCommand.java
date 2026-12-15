package io.github.arthursouto.ecommercestockapi.application.command;

import java.util.UUID;

public record UpdateStockCommand(
        UUID id,
        int available
) {
}
