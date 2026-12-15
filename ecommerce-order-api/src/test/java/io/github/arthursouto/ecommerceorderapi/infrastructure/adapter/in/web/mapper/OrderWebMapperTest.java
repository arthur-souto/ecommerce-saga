package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderItemRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.dto.OrderResponse;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderWebMapperTest {

    private final UUID firstProduct = UUID.randomUUID();
    private final UUID secondProduct = UUID.randomUUID();

    @Test
    void mapsRequestToCommandKeepingItemsOrder() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(
                new CreateOrderItemRequest(firstProduct, 10),
                new CreateOrderItemRequest(secondProduct, 2)));

        CreateOrderCommand command = OrderWebMapper.toCommand(request);

        assertThat(command.items()).hasSize(2);
        assertThat(command.items().get(0).productId()).isEqualTo(firstProduct);
        assertThat(command.items().get(0).quantity()).isEqualTo(10);
        assertThat(command.items().get(1).productId()).isEqualTo(secondProduct);
        assertThat(command.items().get(1).quantity()).isEqualTo(2);
    }

    @Test
    void mapsDomainToResponse() {
        Instant createdAt = Instant.now();
        UUID id = UUID.randomUUID();
        OrderDomain domain = new OrderDomain(
                id, OrderStatus.PENDING, List.of(new OrderItemDomain(firstProduct, 10)), createdAt);

        OrderResponse response = OrderWebMapper.toResponse(domain);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().productId()).isEqualTo(firstProduct);
        assertThat(response.items().getFirst().quantity()).isEqualTo(10);
    }
}
