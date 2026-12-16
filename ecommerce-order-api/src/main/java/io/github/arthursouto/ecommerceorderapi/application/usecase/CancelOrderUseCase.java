package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.mapper.OrderEventMapper;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CancelOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public class CancelOrderUseCase implements CancelOrderInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(CancelOrderUseCase.class);

    private final OrderRepositoryOutputPort orderRepository;
    private final OrderEventOutputPort orderEventPublisher;
    private final TransactionalOutputPort transactionalOutputPort;

    public CancelOrderUseCase(OrderRepositoryOutputPort orderRepository,
                              OrderEventOutputPort orderEventPublisher,
                              TransactionalOutputPort transactionalOutputPort) {
        this.orderRepository = orderRepository;
        this.orderEventPublisher = orderEventPublisher;
        this.transactionalOutputPort = transactionalOutputPort;
    }

    @Override
    public OrderDomain cancel(UUID orderId) {
        return transactionalOutputPort.execute(() -> {
            OrderDomain order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

            if (order.status() == OrderStatus.CANCELLED) {
                LOGGER.info("Order {} is already canceled", orderId);
                return order;
            }

            if (!order.isPending()) {
                throw new ConflictException("Order %s cannot be canceled in status %s".formatted(orderId, order.status()));
            }

            OrderDomain canceled = orderRepository.save(order.withStatus(OrderStatus.CANCELLED));
            orderEventPublisher.publishOrderEvent(OrderEventMapper.toEvent(canceled, TypeOperation.ORDER_CANCELED));
            LOGGER.info("Order {} canceled", orderId);
            return canceled;
        });
    }
}
