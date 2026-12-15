package io.github.arthursouto.ecommerceorderapi.application.port.out;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;

public interface OrderEventOutputPort {

    void publishOrderEvent(OrderEvent event);
}
