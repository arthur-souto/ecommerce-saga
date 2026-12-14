package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.in.StockListenerInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class StockListenerUseCase implements StockListenerInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockListenerUseCase.class);

    private final TransactionalOutputPort transactionalOutputPort;
    private final ProcessedEventRepositoryOutputPort processedEventRepository;
    private final StockRepositoryOutputPort stockRepository;

    public StockListenerUseCase(TransactionalOutputPort transactionalOutputPort,
                                ProcessedEventRepositoryOutputPort processedEventRepository,
                                StockRepositoryOutputPort stockRepository) {
        this.transactionalOutputPort = transactionalOutputPort;
        this.processedEventRepository = processedEventRepository;
        this.stockRepository = stockRepository;
    }

    @Override
    public void listen(ProductEventDomain eventDomain) {
        LOGGER.info("Processing event: {}", eventDomain);

    }
}
