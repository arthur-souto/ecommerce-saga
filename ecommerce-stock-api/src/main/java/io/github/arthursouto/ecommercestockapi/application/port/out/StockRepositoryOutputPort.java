package io.github.arthursouto.ecommercestockapi.application.port.out;

import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockRepositoryOutputPort {

    StockDomain save(StockDomain stock);

    StockDomain update(StockDomain stock);

    void deleteById(UUID id);

    Optional<StockDomain> findById(UUID id);

    List<StockDomain> findByIds(List<UUID> ids);

    Page<StockDomain> findAll(Pageable pageable);

    Page<StockDomain> findAllById(List<UUID> ids, Pageable pageable);

    boolean tryReserve(UUID productId, int quantity);

    boolean tryConfirmReservation(UUID productId, int quantity);

    boolean tryReleaseReservation(UUID productId, int quantity);
}
