package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.ProductDocument;
import org.springframework.stereotype.Component;

public final class ProductDocumentMapper {

    public static ProductDocument toDocument(ProductDomain domain) {
        return new ProductDocument(
                domain.id(),
                domain.sku(),
                domain.name(),
                domain.description(),
                domain.price()
        );
    }

    public static ProductDomain toDomain(ProductDocument document) {
        return new ProductDomain(
                document.id(),
                document.sku(),
                document.name(),
                document.description(),
                document.price()
        );
    }
}
