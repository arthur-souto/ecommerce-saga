package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.port.in.QueryProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public class QueryProductUseCase implements QueryProductInputPort {

    private final ProductRepositoryOutputPort repository;

    public QueryProductUseCase(ProductRepositoryOutputPort repository) {
        this.repository = repository;
    }

    @Override
    public ProductDomain findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Override
    public ProductDomain findBySku(String sku) {
        return repository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Product", sku));
    }

    @Override
    public Page<ProductDomain> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
}
