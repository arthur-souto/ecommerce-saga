package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderListenerTest {

    @Mock
    private OrderListenerInputPort orderListenerInputPort;

    @Test
    void delegatesReceivedMessageToInputPort() {
        new OrderListener(orderListenerInputPort).listen("{}");

        verify(orderListenerInputPort).listen();
    }
}
