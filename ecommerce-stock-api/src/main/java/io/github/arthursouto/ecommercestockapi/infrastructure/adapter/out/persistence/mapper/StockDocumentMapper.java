package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;

public final class StockDocumentMapper {

    private StockDocumentMapper() {
    }

    public static StockDocument toDocument(StockDomain stock) {
        return new StockDocument(
                stock.id(),
                stock.name(),
                stock.sku(),
                stock.available(),
                stock.reserved(),
                stock.active()
        );
    }

    public static StockDomain toDomain(StockDocument document) {
        return new StockDomain(
                document.id(),
                document.name(),
                document.sku(),
                document.available(),
                document.reserved(),
                document.active()
        );
    }
}
