package io.github.arthursouto.ecommercestockapi.domain.model;

import java.util.UUID;

public record StockDomain(
        UUID id,
        String name,
        String sku,
        int available,
        int reserved,
        boolean active
) {

    public boolean canReserve(int quantity) {
        return active && available >= quantity;
    }

    public StockDomain reserve(int quantity) {
        return new StockDomain(id, name, sku, available - quantity, reserved + quantity, active);
    }
}
