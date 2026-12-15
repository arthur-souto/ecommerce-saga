package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.mapper.OrderEventMapper;
import io.github.arthursouto.ecommerceorderapi.application.mapper.OrderMapper;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CreateOrderUseCase implements CreateOrderInputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(CreateOrderUseCase.class);

    private final OrderRepositoryOutputPort orderRepository;
    private final OrderEventOutputPort orderEventPublisher;
    private final TransactionalOutputPort transactionalOutputPort;

    public CreateOrderUseCase(OrderRepositoryOutputPort orderRepository,
                              OrderEventOutputPort orderEventPublisher,
                              TransactionalOutputPort transactionalOutputPort) {
        this.orderRepository = orderRepository;
        this.orderEventPublisher = orderEventPublisher;
        this.transactionalOutputPort = transactionalOutputPort;
    }

    @Override
    public OrderDomain create(CreateOrderCommand command) {
        OrderDomain order = OrderMapper.toDomain(command);

        return transactionalOutputPort.execute(() -> {
            OrderDomain saved = orderRepository.save(order);
            orderEventPublisher.publishOrderEvent(OrderEventMapper.toEvent(saved, TypeOperation.ORDER_CREATED));
            LOGGER.info("Order {} created", saved.id());
            return saved;
        });
    }
}
