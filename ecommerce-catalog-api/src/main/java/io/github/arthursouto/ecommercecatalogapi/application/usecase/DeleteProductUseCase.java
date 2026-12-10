package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;

import java.util.UUID;

public class DeleteProductUseCase implements DeleteProductInputPort {

    private final ProductRepositoryOutputPort repository;

    public DeleteProductUseCase(ProductRepositoryOutputPort repository) {
        this.repository = repository;
    }

    @Override
    public void delete(UUID id) {
        if (repository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Product", id);
        }

        repository.deleteById(id);
    }

    @Override
    public void deleteBySku(String sku) {
        if (repository.findBySku(sku).isEmpty()) {
            throw new ResourceNotFoundException("Product", sku);
        }

        repository.deleteBySku(sku);
    }
}
