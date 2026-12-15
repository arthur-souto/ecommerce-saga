package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.application.port.in.UpdateStockInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;

public class UpdateStockUseCase implements UpdateStockInputPort {

    private final StockRepositoryOutputPort repository;
    private final TransactionalOutputPort transactionalOutputPort;

    public UpdateStockUseCase(StockRepositoryOutputPort repository, TransactionalOutputPort transactionalOutputPort) {
        this.repository = repository;
        this.transactionalOutputPort = transactionalOutputPort;
    }

    @Override
    public StockDomain update(UpdateStockCommand command) {
        return transactionalOutputPort.execute(() -> {
            StockDomain current = repository.findById(command.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Stock", command.id()));

            return repository.update(new StockDomain(
                    current.id(),
                    current.name(),
                    current.sku(),
                    command.available(),
                    current.reserved(),
                    current.active()
            ));
        });
    }
}
