package io.github.arthursouto.ecommerceorderapi.infrastructure.config;

import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.usecase.CreateOrderUseCase;
import io.github.arthursouto.ecommerceorderapi.application.usecase.OrderListenerUseCase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class UseCaseConfigTest {

    private final UseCaseConfig config = new UseCaseConfig();

    @Test
    void buildsCreateOrderUseCase() {
        CreateOrderInputPort port = config.createOrderInputPort(
                mock(OrderRepositoryOutputPort.class),
                mock(OrderEventOutputPort.class),
                mock(TransactionalOutputPort.class));

        assertThat(port).isInstanceOf(CreateOrderUseCase.class);
    }

    @Test
    void buildsOrderListenerUseCase() {
        OrderListenerInputPort port = config.orderListenerInputPort();

        assertThat(port).isInstanceOf(OrderListenerUseCase.class);
    }
}
