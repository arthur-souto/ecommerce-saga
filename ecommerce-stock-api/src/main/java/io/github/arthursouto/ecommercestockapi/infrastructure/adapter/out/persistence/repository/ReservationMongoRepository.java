package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataReservationRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper.ReservationDocumentMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservationMongoRepository implements ReservationRepositoryOutputPort {

    private final SpringDataReservationRepository springDataReservationRepository;

    public ReservationMongoRepository(SpringDataReservationRepository springDataReservationRepository) {
        this.springDataReservationRepository = springDataReservationRepository;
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
}
