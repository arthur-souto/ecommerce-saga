package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.ecommerceorderapi.application.port.in.CancelOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.QueryOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.api.OrderApi;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.mapper.OrderWebMapper;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class OrderController implements OrderApi {

    private final CreateOrderInputPort createOrder;

    private final CancelOrderInputPort cancelOrder;

    private final QueryOrderInputPort queryOrder;

    public OrderController(CreateOrderInputPort createOrder, CancelOrderInputPort cancelOrder,
                           QueryOrderInputPort queryOrder) {
        this.createOrder = createOrder;
        this.cancelOrder = cancelOrder;
        this.queryOrder = queryOrder;
    }

    @Override
    public PagedModel<OrderResponse> findAll(Pageable pageable) {
        return new PagedModel<>(queryOrder.findAll(pageable).map(OrderWebMapper::toResponse));
    }

    @Override
    public OrderResponse findById(UUID orderId) {
        return OrderWebMapper.toResponse(queryOrder.findById(orderId));
    }

    @Override
    public ResponseEntity<OrderResponse> create(CreateOrderRequest request) {
        OrderResponse response = OrderWebMapper.toResponse(
                createOrder.create(OrderWebMapper.toCommand(request))
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    public ResponseEntity<OrderResponse> cancel(UUID orderId) {
        return ResponseEntity.ok(OrderWebMapper.toResponse(cancelOrder.cancel(orderId)));
    }
}
