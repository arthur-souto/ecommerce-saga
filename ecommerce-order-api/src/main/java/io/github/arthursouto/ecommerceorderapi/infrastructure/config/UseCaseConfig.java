package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.usecase.CreateOrderUseCase;
import io.github.arthursouto.ecommerceorderapi.application.usecase.OrderListenerUseCase;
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
    public OrderListenerInputPort orderListenerInputPort() {
        return new OrderListenerUseCase();
    }
}
