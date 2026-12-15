package io.github.arthursouto.ecommerceorderapi.application.mapper;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderMapperTest {

    private final UUID firstProduct = UUID.randomUUID();
    private final UUID secondProduct = UUID.randomUUID();
    private final CreateOrderCommand command = new CreateOrderCommand(List.of(
            new CreateOrderItemCommand(firstProduct, 10),
            new CreateOrderItemCommand(secondProduct, 2)));

    @Test
    void mapsCommandToPendingOrder() {
        OrderDomain order = OrderMapper.toDomain(command);

        assertThat(order.id()).isNotNull();
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.createdAt()).isNotNull();
    }

    @Test
    void mapsItemsKeepingOrder() {
        OrderDomain order = OrderMapper.toDomain(command);

        assertThat(order.items()).hasSize(2);
        assertThat(order.items().get(0).productId()).isEqualTo(firstProduct);
        assertThat(order.items().get(0).quantity()).isEqualTo(10);
        assertThat(order.items().get(1).productId()).isEqualTo(secondProduct);
        assertThat(order.items().get(1).quantity()).isEqualTo(2);
    }

    @Test
    void generatesDistinctIdForEachOrder() {
        OrderDomain first = OrderMapper.toDomain(command);
        OrderDomain second = OrderMapper.toDomain(command);

        assertThat(first.id()).isNotEqualTo(second.id());
    }
}
