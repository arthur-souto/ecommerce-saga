package io.github.arthursouto.ecommerceorderapi.application.port.in;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;

public interface CreateOrderInputPort {

    OrderDomain create(CreateOrderCommand command);
}
