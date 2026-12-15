package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data;

import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface SpringDataOrderRepository extends MongoRepository<OrderDocument, UUID> {
}
