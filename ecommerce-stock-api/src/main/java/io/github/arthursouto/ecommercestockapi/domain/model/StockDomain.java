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
}
