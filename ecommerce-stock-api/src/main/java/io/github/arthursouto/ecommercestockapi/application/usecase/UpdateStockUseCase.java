package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.application.port.in.UpdateStockInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UpdateStockUseCase implements UpdateStockInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpdateStockUseCase.class);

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

            StockDomain updated = repository.update(new StockDomain(
                    current.id(),
                    current.name(),
                    current.sku(),
                    command.available(),
                    current.reserved(),
                    current.active()
            ));

            LOGGER.info("Stock updated: productId={}, sku={}, available={} -> {}",
                    current.id(), current.sku(), current.available(), command.available());

            return updated;
        });
    }
}
