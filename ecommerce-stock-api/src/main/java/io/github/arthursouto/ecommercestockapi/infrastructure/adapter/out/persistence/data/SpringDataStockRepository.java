package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data;

import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataStockRepository extends MongoRepository<StockDocument, UUID> {

    Page<StockDocument> findByIdIn(List<UUID> ids, Pageable pageable);
}
