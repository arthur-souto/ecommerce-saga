package io.github.arthursouto.ecommerceorderapi.application.mapper;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderEventMapperTest {

    private final UUID productId = UUID.randomUUID();
    private final OrderDomain order = new OrderDomain(
            UUID.randomUUID(), OrderStatus.PENDING, List.of(new OrderItemDomain(productId, 10)), Instant.now());

    @ParameterizedTest
    @EnumSource(TypeOperation.class)
    void mapsOrderToEvent(TypeOperation typeOperation) {
        OrderEvent event = OrderEventMapper.toEvent(order, typeOperation);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.orderId()).isEqualTo(order.id());
        assertThat(event.occurredAt()).isNotNull();
        assertThat(event.typeOperation()).isEqualTo(typeOperation);
        assertThat(event.items()).hasSize(1);
        assertThat(event.items().getFirst().productId()).isEqualTo(productId);
        assertThat(event.items().getFirst().quantity()).isEqualTo(10);
    }

    @Test
    void generatesDistinctIdForEachEvent() {
        OrderEvent first = OrderEventMapper.toEvent(order, TypeOperation.ORDER_CREATED);
        OrderEvent second = OrderEventMapper.toEvent(order, TypeOperation.ORDER_CREATED);

        assertThat(first.eventId()).isNotEqualTo(second.eventId());
    }
}
