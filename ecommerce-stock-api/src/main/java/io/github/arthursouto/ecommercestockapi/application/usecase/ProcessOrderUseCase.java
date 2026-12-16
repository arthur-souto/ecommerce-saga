package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.in.ProcessOrderInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConcurrentReservationChangeException;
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
        LOGGER.info("Processing order event: eventId={}, orderId={}, type={}",
                orderEventDomain.eventId(), orderEventDomain.orderId(), orderEventDomain.typeOperation());

        try {
            transactionalOutputPort.execute(() -> {
               if(processedEventRepositoryOutputPort.existsByEventId(orderEventDomain.eventId())) {
                   LOGGER.info("Order event already processed: eventId={}, orderId={}",
                           orderEventDomain.eventId(), orderEventDomain.orderId());
                   return null;
               }

               switch (orderEventDomain.typeOperation()) {
                   case ORDER_CREATED -> handleOrderCreatedEvent(orderEventDomain);
                   case ORDER_CONFIRMED -> handleOrderConfirmedEvent(orderEventDomain);
                   case ORDER_CANCELED -> handleOrderCancelledEvent(orderEventDomain);
                   default -> throw new IllegalStateException("Unsupported event: " + orderEventDomain.typeOperation());
               }

               processedEventRepositoryOutputPort.register(
                       new ProcessedEventDomain(orderEventDomain.eventId(), Instant.now())
               );
               LOGGER.info("Order event processed successfully: eventId={}, orderId={}",
                       orderEventDomain.eventId(), orderEventDomain.orderId());
                return null;
            });
        }

        catch (DataIntegrityViolationException e) {
            LOGGER.info("Order event processed concurrently: eventId={}, orderId={}",
                    orderEventDomain.eventId(), orderEventDomain.orderId());
        }

    }

    private void handleOrderConfirmedEvent(OrderEventDomain orderEventDomain) {
        LOGGER.info("Received order_event_confirmed event_id: {}, orderId={}",
                orderEventDomain.eventId(), orderEventDomain.orderId());

        ReservationDomain reservationDomain = reservationRepositoryOutputPort
                .findByOrderId(orderEventDomain.orderId())
                .orElseThrow(() -> new BusinessRuleException("Reservation not found for order " + orderEventDomain.orderId()));

        if (reservationDomain.status() != ReservationStatus.RESERVED) {
            LOGGER.warn("Reservation is not RESERVED, ignoring confirmation: orderId={}, status={}",
                    reservationDomain.orderId(), reservationDomain.status());
            return;
        }

        if(!reservationRepositoryOutputPort.tryConfirm(orderEventDomain.orderId())) {
            throw new ConcurrentReservationChangeException(orderEventDomain.orderId());
        }

        reservationDomain.items().stream()
                .sorted(Comparator.comparing(ReservationItemDomain::productId))
                .forEach(item -> {
                    if (!stockRepositoryOutputPort.tryConfirmReservation(item.productId(), item.quantity())) {
                        throw new ConcurrentStockChangeException(item.productId());
                    }
                });

        LOGGER.info("Reservation confirmed: orderId={}", orderEventDomain.orderId());
    }

    private void handleOrderCancelledEvent(OrderEventDomain orderEventDomain) {
        LOGGER.info("Received order_event_canceled event_id: {}, orderId={}",
                orderEventDomain.eventId(), orderEventDomain.orderId());

        Optional<ReservationDomain> reservation = reservationRepositoryOutputPort
                .findByOrderId(orderEventDomain.orderId());

        if (reservation.isEmpty()) {
            LOGGER.warn("Reservation not found, ignoring cancellation: orderId={}", orderEventDomain.orderId());
            return;
        }

        ReservationDomain reservationDomain = reservation.get();

        if (reservationDomain.status() != ReservationStatus.RESERVED) {
            LOGGER.warn("Reservation is not RESERVED, ignoring cancellation: orderId={}, status={}",
                    reservationDomain.orderId(), reservationDomain.status());
            return;
        }

        if (!reservationRepositoryOutputPort.tryCancel(orderEventDomain.orderId())) {
            throw new ConcurrentReservationChangeException(orderEventDomain.orderId());
        }

        reservationDomain.items().stream()
                .sorted(Comparator.comparing(ReservationItemDomain::productId))
                .forEach(item -> {
                    if (!stockRepositoryOutputPort.tryReleaseReservation(item.productId(), item.quantity())) {
                        throw new ConcurrentStockChangeException(item.productId());
                    }
                });

        LOGGER.info("Reservation canceled and stock released: orderId={}", orderEventDomain.orderId());
    }

    private void handleOrderCreatedEvent(OrderEventDomain orderEventDomain) {
        LOGGER.info("Received order_event_created event_id: {}, orderId={}, items={}",
                orderEventDomain.eventId(), orderEventDomain.orderId(), orderEventDomain.items());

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
        LOGGER.info("Stock rejected, registering STOCK_REJECTED event: orderId={}, reason={}, unavailableItems={}",
                orderEventDomain.orderId(), reason, items);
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

        LOGGER.info("Stock reserved, registering STOCK_RESERVED event: orderId={}", orderEventDomain.orderId());
        stockEventOutputPort.publishStockEvent(StockEvent.reserved(orderEventDomain.orderId()));
    }
}
