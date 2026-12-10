package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxRepository extends MongoRepository<OutboxDocument, UUID> {
    List<OutboxDocument> findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByCreatedAtAsc();

    boolean existsByKeyAndFailedAtIsNotNull(String key);

    long deleteByPublishedAtBefore(Instant cutoff);
}
