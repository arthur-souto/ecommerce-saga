package io.github.arthursouto.ecommercestockapi.application.port.out;

import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockRepositoryOutputPort {

    StockDomain save(StockDomain stock);

    Optional<StockDomain> findById(UUID id);

    Page<StockDomain> findAllById(List<UUID> ids, Pageable pageable);
}
