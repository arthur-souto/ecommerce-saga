package io.github.arthursouto.ecommerceorderapi.application.port.in;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;

import java.util.UUID;

public interface CancelOrderInputPort {

    OrderDomain cancel(UUID orderId);
}
