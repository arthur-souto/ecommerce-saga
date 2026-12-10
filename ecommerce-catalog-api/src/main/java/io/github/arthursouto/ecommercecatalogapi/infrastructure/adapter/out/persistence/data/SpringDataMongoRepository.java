package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.data;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.ProductDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataMongoRepository extends MongoRepository<ProductDocument, UUID> {

    Optional<ProductDocument> findBySku(String sku);

    void deleteBySku(String sku);
}
