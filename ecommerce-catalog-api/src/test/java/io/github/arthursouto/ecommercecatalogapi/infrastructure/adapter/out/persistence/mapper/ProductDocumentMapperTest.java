package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.ProductDocument;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductDocumentMapperTest {

    private final UUID id = UUID.randomUUID();
    private final ProductDomain domain =
            new ProductDomain(id, "KB-001", "Keyboard", "Brown switches", BigDecimal.TEN);
    private final ProductDocument document =
            new ProductDocument(id, "KB-001", "Keyboard", "Brown switches", BigDecimal.TEN);

    @Test
    void mapsDomainToDocument() {
        assertThat(ProductDocumentMapper.toDocument(domain)).isEqualTo(document);
    }

    @Test
    void mapsDocumentToDomain() {
        assertThat(ProductDocumentMapper.toDomain(document)).isEqualTo(domain);
    }
}
