package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

import java.util.UUID;

public class CreateProductUseCase implements CreateProductInputPort {

    private final ProductRepositoryOutputPort repository;

    public CreateProductUseCase(ProductRepositoryOutputPort repository) {
        this.repository = repository;
    }

    @Override
    public ProductDomain create(CreateProductCommand command) {
        if (repository.findBySku(command.sku()).isPresent()) {
            throw new ConflictException("Product already exists with sku: " + command.sku());
        }

        return repository.save(new ProductDomain(
                UUID.randomUUID(),
                command.sku(),
                command.name(),
                command.description(),
                command.price()
        ));
    }
}
