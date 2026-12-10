package io.github.arthursouto.ecommercecatalogapi.application.mapper;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

public final class ProductEventMapper {

    public static ProductEvent toEvent(ProductDomain productDomain, EventType eventType) {
        return new ProductEvent(
                java.util.UUID.randomUUID(),
                productDomain.id(),
                productDomain.name(),
                productDomain.sku(),
                eventType
        );
    }
}
