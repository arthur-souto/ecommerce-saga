package io.github.arthursouto.ecommercecatalogapi.application.port.in;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

public interface CreateProductInputPort {

    ProductDomain create(CreateProductCommand command);
}
