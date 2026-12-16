package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import io.github.arthursouto.ecommerceorderapi.application.port.in.CancelOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.QueryOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.usecase.CancelOrderUseCase;
import io.github.arthursouto.ecommerceorderapi.application.usecase.CreateOrderUseCase;
import io.github.arthursouto.ecommerceorderapi.application.usecase.OrderListenerUseCase;
import io.github.arthursouto.ecommerceorderapi.application.usecase.QueryOrderUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public CreateOrderInputPort createOrderInputPort(OrderRepositoryOutputPort orderRepository,
                                                     OrderEventOutputPort orderEventPublisher,
                                                     TransactionalOutputPort transactionalOutputPort) {
        return new CreateOrderUseCase(orderRepository, orderEventPublisher, transactionalOutputPort);
    }

    @Bean
    public CancelOrderInputPort cancelOrderInputPort(OrderRepositoryOutputPort orderRepository,
                                                     OrderEventOutputPort orderEventPublisher,
                                                     TransactionalOutputPort transactionalOutputPort) {
        return new CancelOrderUseCase(orderRepository, orderEventPublisher, transactionalOutputPort);
    }

    @Bean
    public QueryOrderInputPort queryOrderInputPort(OrderRepositoryOutputPort orderRepository) {
        return new QueryOrderUseCase(orderRepository);
    }

    @Bean
    public OrderListenerInputPort orderListenerInputPort(TransactionalOutputPort transactionalOutputPort,
                                                         ProcessedEventRepositoryOutputPort processedEventRepository,
                                                         OrderRepositoryOutputPort orderRepository,
                                                         OrderEventOutputPort orderEventPublisher) {
        return new OrderListenerUseCase(transactionalOutputPort, processedEventRepository,
                orderRepository, orderEventPublisher);
    }
}
