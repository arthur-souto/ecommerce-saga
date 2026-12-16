package io.github.arthursouto.ecommerceorderapi.application.port.in;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface QueryOrderInputPort {

    OrderDomain findById(UUID orderId);

    Page<OrderDomain> findAll(Pageable pageable);
}
