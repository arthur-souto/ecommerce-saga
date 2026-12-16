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
    void buildsCancelOrderUseCase() {
        CancelOrderInputPort port = config.cancelOrderInputPort(
                mock(OrderRepositoryOutputPort.class),
                mock(OrderEventOutputPort.class),
                mock(TransactionalOutputPort.class));

        assertThat(port).isInstanceOf(CancelOrderUseCase.class);
    }

    @Test
    void buildsQueryOrderUseCase() {
        QueryOrderInputPort port = config.queryOrderInputPort(mock(OrderRepositoryOutputPort.class));

        assertThat(port).isInstanceOf(QueryOrderUseCase.class);
    }

    @Test
    void buildsOrderListenerUseCase() {
        OrderListenerInputPort port = config.orderListenerInputPort(
                mock(TransactionalOutputPort.class),
                mock(ProcessedEventRepositoryOutputPort.class),
                mock(OrderRepositoryOutputPort.class),
                mock(OrderEventOutputPort.class));

        assertThat(port).isInstanceOf(OrderListenerUseCase.class);
    }
}
