package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

public class UpdateProductUseCase implements UpdateProductInputPort {

    private final ProductRepositoryOutputPort repository;

    public UpdateProductUseCase(ProductRepositoryOutputPort repository) {
        this.repository = repository;
    }

    @Override
    public ProductDomain update(UpdateProductCommand command) {
        ProductDomain current = repository.findBySku(command.sku())
                .orElseThrow(() -> new ResourceNotFoundException("Product", command.sku()));

        return repository.save(new ProductDomain(
                current.id(),
                current.sku(),
                command.name() != null ? command.name() : current.name(),
                command.description() != null ? command.description() : current.description(),
                command.price() != null ? command.price() : current.price()
        ));
    }
}
