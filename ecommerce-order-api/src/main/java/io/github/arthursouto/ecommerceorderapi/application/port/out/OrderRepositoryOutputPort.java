package io.github.arthursouto.ecommerceorderapi.application.port.out;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepositoryOutputPort {

    OrderDomain save(OrderDomain order);

    Optional<OrderDomain> findById(UUID id);

    Page<OrderDomain> findAll(Pageable pageable);
}
