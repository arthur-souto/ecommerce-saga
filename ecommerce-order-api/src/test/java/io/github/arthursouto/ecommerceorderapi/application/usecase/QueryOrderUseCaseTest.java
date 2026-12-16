package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryOrderUseCaseTest {

    private final UUID orderId = UUID.randomUUID();

    @Mock
    private OrderRepositoryOutputPort orderRepository;

    @InjectMocks
    private QueryOrderUseCase useCase;

    @Test
    void returnsExistingOrder() {
        OrderDomain order = new OrderDomain(orderId, OrderStatus.PENDING, List.of(), Instant.now());
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThat(useCase.findById(orderId)).isEqualTo(order);
    }

    @Test
    void failsWhenOrderDoesNotExist() {
        assertThatThrownBy(() -> useCase.findById(orderId)).isInstanceOf(ResourceNotFoundException.class);
    }
}
