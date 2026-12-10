package io.github.arthursouto.ecommercecatalogapi.application.port.in;

import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

public interface UpdateProductInputPort {

    ProductDomain update(UpdateProductCommand command);
}
