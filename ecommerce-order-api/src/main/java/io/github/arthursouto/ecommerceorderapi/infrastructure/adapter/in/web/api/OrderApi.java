package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.api;

import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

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

    @Operation(summary = "List orders with pagination", description = "Newest orders come first by default")
    @ApiResponse(responseCode = "200", description = "Page of orders")
    @GetMapping
    PagedModel<OrderResponse> findAll(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable);

    @Operation(summary = "Find an order by id")
    @ApiResponse(responseCode = "200", description = "Order found")
    @ApiResponse(responseCode = "400", description = "Invalid order id",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Order not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{orderId}")
    OrderResponse findById(@PathVariable("orderId") UUID orderId);

    @Operation(summary = "Cancel an order",
            description = "Cancels a PENDING order and publishes the ORDER_CANCELED event through the outbox")
    @ApiResponse(responseCode = "200", description = "Order canceled, or already canceled")
    @ApiResponse(responseCode = "400", description = "Invalid order id",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Order not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Order can no longer be canceled, or concurrent modification",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{orderId}/cancel")
    ResponseEntity<OrderResponse> cancel(@PathVariable("orderId") UUID orderId);
}
