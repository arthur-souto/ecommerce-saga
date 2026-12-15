package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.in.StockListenerInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

public class StockListenerUseCase implements StockListenerInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(StockListenerUseCase.class);
    private static final int INITIAL_STOCK_QUANTITY = 0;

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

        if(processedEventRepository.existsByEventId(eventDomain.eventId())) {
            LOGGER.info("Event already processed: {}", eventDomain.eventId());
            return;
        }

        switch (eventDomain.eventType()) {
            case PRODUCT_CREATED -> handleProductCreatedEvent(eventDomain);
            case PRODUCT_UPDATED -> handleProductUpdatedEvent(eventDomain);
            case PRODUCT_DELETED -> handleProductDeletedEvent(eventDomain);
        }
    }

    private void handleProductCreatedEvent(ProductEventDomain eventDomain) {
        StockDomain stockDomain = new StockDomain(
                eventDomain.productId(),
                eventDomain.name(),
                eventDomain.sku(),
                INITIAL_STOCK_QUANTITY,
                INITIAL_STOCK_QUANTITY,
                true
        );

        ProcessedEventDomain processedEventDomain = new ProcessedEventDomain(
                eventDomain.eventId(),
                Instant.now()
        );

        transactionalOutputPort.execute(() -> {
            processedEventRepository.register(processedEventDomain);
            return stockRepository.save(stockDomain);
        });
    }

    private void handleProductUpdatedEvent(ProductEventDomain eventDomain) {
        ProcessedEventDomain processedEventDomain = new ProcessedEventDomain(
                eventDomain.eventId(),
                Instant.now()
        );

        transactionalOutputPort.execute(() -> {
            processedEventRepository.register(processedEventDomain);

            StockDomain current = stockRepository.findById(eventDomain.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stock", eventDomain.productId()));

            StockDomain updated = new StockDomain(
                    current.id(),
                    eventDomain.name(),
                    eventDomain.sku(),
                    current.available(),
                    current.reserved(),
                    current.active()
            );

            return stockRepository.update(updated);
        });
    }

    private void handleProductDeletedEvent(ProductEventDomain eventDomain) {
        ProcessedEventDomain processedEventDomain = new ProcessedEventDomain(
                eventDomain.eventId(),
                Instant.now()
        );

        transactionalOutputPort.execute(() -> {
            processedEventRepository.register(processedEventDomain);
            stockRepository.deleteById(eventDomain.productId());
            return null;
        });
    }
}
