package io.github.arthursouto.ecommercecatalogapi.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductDomain(
        UUID id,
        String sku,
        String name,
        String description,
        BigDecimal price
) {
}
