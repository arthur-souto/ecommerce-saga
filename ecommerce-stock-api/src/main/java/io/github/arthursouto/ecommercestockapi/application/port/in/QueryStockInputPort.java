package io.github.arthursouto.ecommercestockapi.application.port.in;

import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface QueryStockInputPort {

    StockDomain findById(UUID id);

    Page<StockDomain> findAll(Pageable pageable);
}
