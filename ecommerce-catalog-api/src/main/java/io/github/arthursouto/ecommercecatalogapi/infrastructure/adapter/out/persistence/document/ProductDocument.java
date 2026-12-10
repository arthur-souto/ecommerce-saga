package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.UUID;

@Document(collection = "products")
public record ProductDocument(
        @Id UUID id,
        @Indexed(unique = true)
        String sku,
        String name,
        String description,
        BigDecimal price
) {
}
