package io.github.arthursouto.ecommercecatalogapi.application.port.out;

import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;

public interface ProductEventProducer {

    void publishProductEvent(ProductEvent event);
}
