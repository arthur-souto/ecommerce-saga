package io.github.arthursouto.ecommercecatalogapi.application.port.out;

import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryOutputPort {

    ProductDomain save(ProductDomain product);

    Optional<ProductDomain> findById(UUID id);

    Page<ProductDomain> findAll(Pageable pageable);

    Optional<ProductDomain> findBySku(String sku);

    void deleteBySku(String sku);

    void deleteById(UUID id);
}
