package io.github.arthursouto.ecommerceorderapi.application.port.out;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;

public interface OrderRepositoryOutputPort {

    OrderDomain save(OrderDomain order);
}
