package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.api;

import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Orders", description = "Order management")
@RequestMapping("/api/v1/orders")
public interface OrderApi {

    @Operation(summary = "Create an order",
            description = "Creates the order as PENDING and publishes the ORDER_CREATED event through the outbox")
    @ApiResponse(responseCode = "201", description = "Order created")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent modification, retry the request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request);
}
