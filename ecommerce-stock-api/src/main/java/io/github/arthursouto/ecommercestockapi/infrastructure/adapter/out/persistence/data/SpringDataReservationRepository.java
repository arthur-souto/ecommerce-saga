package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data;

import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataReservationRepository extends MongoRepository<ReservationDocument, UUID> {

    Optional<ReservationDocument> findByOrderId(UUID orderId);
}
