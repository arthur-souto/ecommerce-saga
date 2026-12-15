package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.api.OrderApi;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.mapper.OrderWebMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController implements OrderApi {

    private final CreateOrderInputPort createOrder;

    public OrderController(CreateOrderInputPort createOrder) {
        this.createOrder = createOrder;
    }

    @Override
    public ResponseEntity<OrderResponse> create(CreateOrderRequest request) {
        OrderResponse response = OrderWebMapper.toResponse(
                createOrder.create(OrderWebMapper.toCommand(request))
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
