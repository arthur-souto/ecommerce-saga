package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.mapper.OrderEventMapper;
import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Optional;

public class OrderListenerUseCase implements OrderListenerInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderListenerUseCase.class);

    private final TransactionalOutputPort transactionalOutputPort;
    private final OrderRepositoryOutputPort orderRepositoryOutputPort;
    private final OrderEventOutputPort orderEventOutputPort;

    private final ProcessedEventRepositoryOutputPort processedEventRepository;

    public OrderListenerUseCase(TransactionalOutputPort transactionalOutputPort,
                                ProcessedEventRepositoryOutputPort processedEventRepository,
                                OrderRepositoryOutputPort orderRepositoryOutputPort,
                                OrderEventOutputPort orderEventOutputPort) {
        this.transactionalOutputPort = transactionalOutputPort;
        this.processedEventRepository = processedEventRepository;
        this.orderRepositoryOutputPort = orderRepositoryOutputPort;
        this.orderEventOutputPort = orderEventOutputPort;
    }

    @Override
    public void listen(StockEvent stockEvent) {
        try {
            transactionalOutputPort.execute(() -> {
                if (processedEventRepository.existsByEventId(stockEvent.eventId())) {
                    LOGGER.info("Event already processed: {}", stockEvent.eventId());
                    return null;
                }

                switch (stockEvent.typeOperation()) {
                    case STOCK_RESERVED -> {
                        LOGGER.info("Received stock_event_reserved event_id: {}", stockEvent.eventId());
                        changeStatus(stockEvent, OrderStatus.CONFIRMED).ifPresent(this::publishConfirmation);
                    }
                    case STOCK_REJECTED -> {
                        LOGGER.info("Received stock_event_rejected event_id: {}", stockEvent.eventId());
                        changeStatus(stockEvent, OrderStatus.CANCELLED).ifPresent(this::publishCancellation);
                    }
                }

                processedEventRepository.register(
                        new ProcessedEventDomain(stockEvent.eventId(), Instant.now())
                );

                LOGGER.info("Event processed successfully: {}", stockEvent.eventId());

                return null;
            });
        } catch (DataIntegrityViolationException ex) {
            LOGGER.info("Event processed concurrently: {}", stockEvent.eventId());
        }
    }

    private Optional<OrderDomain> changeStatus(StockEvent stockEvent, OrderStatus newStatus) {
        OrderDomain order = orderRepositoryOutputPort.findById(stockEvent.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", stockEvent.orderId()));

        if (!order.isPending()) {
            LOGGER.info("Order {} ignored {} in status {}", order.id(), stockEvent.typeOperation(), order.status());
            return Optional.empty();
        }

        return Optional.of(orderRepositoryOutputPort.save(order.withStatus(newStatus)));
    }

    private void publishConfirmation(OrderDomain order) {
        LOGGER.info("Order confirmed, registering ORDER_CONFIRMED event: orderId={}", order.id());
        orderEventOutputPort.publishOrderEvent(OrderEventMapper.toEvent(order, TypeOperation.ORDER_CONFIRMED));
    }

    private void publishCancellation(OrderDomain order) {
        LOGGER.info("Order canceled, registering ORDER_CANCELED event: orderId={}", order.id());
        orderEventOutputPort.publishOrderEvent(OrderEventMapper.toEvent(order, TypeOperation.ORDER_CANCELED));
    }
}
