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
import org.springframework.dao.DataIntegrityViolationException;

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
        LOGGER.info("Processing product event: eventId={}, productId={}, sku={}, type={}",
                eventDomain.eventId(), eventDomain.productId(), eventDomain.sku(), eventDomain.eventType());

        try {
            transactionalOutputPort.execute(() -> {
                if (processedEventRepository.existsByEventId(eventDomain.eventId())) {
                    LOGGER.info("Product event already processed: eventId={}, productId={}",
                            eventDomain.eventId(), eventDomain.productId());
                    return null;
                }

                switch (eventDomain.eventType()) {
                    case PRODUCT_CREATED -> handleProductCreatedEvent(eventDomain);
                    case PRODUCT_UPDATED -> handleProductUpdatedEvent(eventDomain);
                    case PRODUCT_DELETED -> handleProductDeletedEvent(eventDomain);
                }

                processedEventRepository.register(
                        new ProcessedEventDomain(eventDomain.eventId(), Instant.now())
                );

                LOGGER.info("Product event processed successfully: eventId={}, productId={}",
                        eventDomain.eventId(), eventDomain.productId());

                return null;
            });
        }

        catch (DataIntegrityViolationException e) {
            LOGGER.info("Product event processed concurrently: eventId={}, productId={}",
                    eventDomain.eventId(), eventDomain.productId());
        }
    }

    private void handleProductCreatedEvent(ProductEventDomain eventDomain) {
        LOGGER.info("Received product_event_created event_id: {}, productId={}",
                eventDomain.eventId(), eventDomain.productId());

        StockDomain stockDomain = new StockDomain(
                eventDomain.productId(),
                eventDomain.name(),
                eventDomain.sku(),
                INITIAL_STOCK_QUANTITY,
                INITIAL_STOCK_QUANTITY,
                true
        );
        stockRepository.save(stockDomain);
    }

    private void handleProductUpdatedEvent(ProductEventDomain eventDomain) {
        LOGGER.info("Received product_event_updated event_id: {}, productId={}",
                eventDomain.eventId(), eventDomain.productId());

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
        stockRepository.update(updated);
    }

    private void handleProductDeletedEvent(ProductEventDomain eventDomain) {
        LOGGER.info("Received product_event_deleted event_id: {}, productId={}",
                eventDomain.eventId(), eventDomain.productId());

        stockRepository.deleteById(eventDomain.productId());
    }
}
