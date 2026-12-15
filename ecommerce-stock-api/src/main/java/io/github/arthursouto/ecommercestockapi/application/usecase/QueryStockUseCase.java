package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.in.QueryStockInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public class QueryStockUseCase implements QueryStockInputPort {

    private final StockRepositoryOutputPort repository;

    public QueryStockUseCase(StockRepositoryOutputPort repository) {
        this.repository = repository;
    }

    @Override
    public StockDomain findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock", id));
    }

    @Override
    public Page<StockDomain> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
}
