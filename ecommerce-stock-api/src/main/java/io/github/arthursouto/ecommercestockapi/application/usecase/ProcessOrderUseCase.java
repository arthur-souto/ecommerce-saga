package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.in.ProcessOrderInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConcurrentStockChangeException;
import io.github.arthursouto.ecommercestockapi.domain.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class ProcessOrderUseCase implements ProcessOrderInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessOrderUseCase.class);

    private final TransactionalOutputPort transactionalOutputPort;
    private final ProcessedEventRepositoryOutputPort processedEventRepositoryOutputPort;
    private final StockRepositoryOutputPort stockRepositoryOutputPort;
    private final ReservationRepositoryOutputPort reservationRepositoryOutputPort;
    private final StockEventOutputPort stockEventOutputPort;

    public ProcessOrderUseCase(TransactionalOutputPort transactionalOutputPort,
                               ProcessedEventRepositoryOutputPort processedEventRepositoryOutputPort,
                               StockRepositoryOutputPort stockRepositoryOutputPort,
                               ReservationRepositoryOutputPort reservationRepositoryOutputPort,
                               StockEventOutputPort stockEventOutputPort) {
        this.transactionalOutputPort = transactionalOutputPort;
        this.processedEventRepositoryOutputPort = processedEventRepositoryOutputPort;
        this.stockRepositoryOutputPort = stockRepositoryOutputPort;
        this.reservationRepositoryOutputPort = reservationRepositoryOutputPort;
        this.stockEventOutputPort = stockEventOutputPort;
    }

    @Override
    public void processOrder(OrderEventDomain orderEventDomain) {
        LOGGER.info("Processing event {} for order {}", orderEventDomain.eventId(), orderEventDomain.orderId());

        try {
            transactionalOutputPort.execute(() -> {
               if(processedEventRepositoryOutputPort.existsByEventId(orderEventDomain.eventId())) {
                   LOGGER.info("Event already processed: {}", orderEventDomain.eventId());
                   return null;
               }

               switch (orderEventDomain.typeOperation()) {
                   case ORDER_CREATED -> handleOrderCreatedEvent(orderEventDomain);
                   default -> throw new IllegalStateException("Unsupported event: " + orderEventDomain.typeOperation());
               }


               processedEventRepositoryOutputPort.register(
                       new ProcessedEventDomain(orderEventDomain.eventId(), Instant.now())
               );
                return null;
            });
        }

        catch (DataIntegrityViolationException e) {
            LOGGER.info("Event processed concurrently");
        }

    }

    private void handleOrderCreatedEvent(OrderEventDomain orderEventDomain) {
        Map<UUID, Integer> request = orderEventDomain.items().stream()
                .collect(Collectors.toMap(
                        OrderEventItemDomain::productId,
                        OrderEventItemDomain::quantity,
                        Integer::sum
                        ));

        List<StockDomain> stocks = stockRepositoryOutputPort.findByIds(List.copyOf(request.keySet()));
        Set<UUID> found = stocks.stream().map(StockDomain::id).collect(Collectors.toSet());

        List<UnavailableItem> missing = request.entrySet().stream()
                .filter(entry -> !found.contains(entry.getKey()))
                .map(entry -> new UnavailableItem(entry.getKey(), entry.getValue(), 0))
                .toList();

        if (!missing.isEmpty()) {
            reject(orderEventDomain, StockRejectionReason.PRODUCT_NOT_FOUND, missing);
            return;
        }

        List<UnavailableItem> unavailableItems = stocks.stream()
                .filter(s -> !s.canReserve(request.get(s.id())))
                .map(s -> new UnavailableItem(s.id(), request.get(s.id()), s.available()))
                .toList();

        if (!unavailableItems.isEmpty()) {
            reject(orderEventDomain, StockRejectionReason.INSUFFICIENT_STOCK, unavailableItems);
            return;
        }

        reserve(orderEventDomain, request);
    }

    private void reject(OrderEventDomain orderEventDomain, StockRejectionReason reason, List<UnavailableItem> items) {
        stockEventOutputPort.publishStockEvent(StockEvent.rejected(orderEventDomain.orderId(), reason, items));
    }

    private void reserve(OrderEventDomain orderEventDomain, Map<UUID, Integer> request) {
        new TreeMap<>(request).forEach((productId, quantity) -> {
            if (!stockRepositoryOutputPort.tryReserve(productId, quantity)) {
                throw new ConcurrentStockChangeException(productId);
            }
        });

        reservationRepositoryOutputPort.save(new ReservationDomain(
                UUID.randomUUID(),
                orderEventDomain.orderId(),
                ReservationStatus.RESERVED,
                request.entrySet().stream()
                        .map(entry -> new ReservationItemDomain(entry.getKey(), entry.getValue()))
                        .toList(),
                Instant.now()
        ));

        stockEventOutputPort.publishStockEvent(StockEvent.reserved(orderEventDomain.orderId()));
    }
}
