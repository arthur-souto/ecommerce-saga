package io.github.arthursouto.ecommercecatalogapi.application.port.in;

import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface QueryProductInputPort {

    ProductDomain findById(UUID id);

    ProductDomain findBySku(String sku);

    Page<ProductDomain> findAll(Pageable pageable);
}
