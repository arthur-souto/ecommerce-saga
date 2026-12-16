package io.github.arthursouto.ecommerceorderapi.application.port.in;

import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;

public interface OrderListenerInputPort {

    void listen(StockEvent stockEvent);
}
