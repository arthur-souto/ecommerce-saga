package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

@Document(collection = "stock")
public record StockDocument(
        @Id UUID id,
        String name,
        @Indexed(unique = true)
        String sku,
        int available,
        int reserved,
        boolean active
) {
}
