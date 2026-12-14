package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data;

import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ProcessedEventDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface SpringDataProcessedEventRepository extends MongoRepository<ProcessedEventDocument, UUID> {

    boolean existsByEventId(UUID eventId);
}
