package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationStatus;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataReservationRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper.ReservationDocumentMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservationMongoRepository implements ReservationRepositoryOutputPort {

    private final SpringDataReservationRepository springDataReservationRepository;
    private final MongoTemplate mongoTemplate;

    public ReservationMongoRepository(SpringDataReservationRepository springDataReservationRepository, MongoTemplate mongoTemplate) {
        this.springDataReservationRepository = springDataReservationRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public ReservationDomain save(ReservationDomain reservation) {
        try {
            return ReservationDocumentMapper.toDomain(
                    springDataReservationRepository.save(ReservationDocumentMapper.toDocument(reservation))
            );
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Reservation already exists for order: " + reservation.orderId());
        }
    }

    @Override
    public Optional<ReservationDomain> findByOrderId(UUID orderId) {
        return springDataReservationRepository.findByOrderId(orderId)
                .map(ReservationDocumentMapper::toDomain);
    }

    @Override
    public boolean tryConfirm(UUID orderId) {
        return tryChangeStatusFromReserved(orderId, ReservationStatus.CONFIRMED);
    }

    @Override
    public boolean tryCancel(UUID orderId) {
        return tryChangeStatusFromReserved(orderId, ReservationStatus.CANCELED);
    }

    private boolean tryChangeStatusFromReserved(UUID orderId, ReservationStatus status) {
        Query query = new Query(Criteria.where("orderId").is(orderId)
                .and("status").is(ReservationStatus.RESERVED));
        Update update = new Update().set("status", status);

        return mongoTemplate.updateFirst(query, update, ReservationDocument.class)
                .getModifiedCount() == 1;
    }
}
