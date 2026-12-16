package io.github.arthursouto.ecommercestockapi.application.port.out;

import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;

import java.util.Optional;
import java.util.UUID;

public interface ReservationRepositoryOutputPort {

    ReservationDomain save(ReservationDomain reservation);

    Optional<ReservationDomain> findByOrderId(UUID orderId);

    boolean tryConfirm(UUID orderId);

    boolean tryCancel(UUID orderId);
}
