package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancelOrderUseCaseTest {

    private final UUID orderId = UUID.randomUUID();

    @Mock
    private OrderRepositoryOutputPort orderRepository;

    @Mock
    private OrderEventOutputPort orderEventPublisher;

    private CancelOrderUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CancelOrderUseCase(orderRepository, orderEventPublisher, new DirectTransaction());
    }

    @Test
    void cancelsPendingOrderAndPublishesCancellation() {
        OrderDomain order = givenOrder(OrderStatus.PENDING);
        when(orderRepository.save(any())).thenAnswer(returnsFirstArg());

        OrderDomain result = useCase.cancel(orderId);

        assertThat(result).isEqualTo(order.withStatus(OrderStatus.CANCELLED));
        ArgumentCaptor<OrderEvent> published = ArgumentCaptor.forClass(OrderEvent.class);
        verify(orderEventPublisher).publishOrderEvent(published.capture());
        assertThat(published.getValue().orderId()).isEqualTo(orderId);
        assertThat(published.getValue().typeOperation()).isEqualTo(TypeOperation.ORDER_CANCELED);
    }

    @Test
    void doesNotPublishAgainWhenOrderIsAlreadyCanceled() {
        OrderDomain order = givenOrder(OrderStatus.CANCELLED);

        assertThat(useCase.cancel(orderId)).isEqualTo(order);

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(orderEventPublisher);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"STOCK_RESERVED", "CONFIRMED"})
    void rejectsCancellationOfOrderThatIsNoLongerPending(OrderStatus status) {
        givenOrder(status);

        assertThatThrownBy(() -> useCase.cancel(orderId)).isInstanceOf(ConflictException.class);

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(orderEventPublisher);
    }

    @Test
    void failsWhenOrderDoesNotExist() {
        assertThatThrownBy(() -> useCase.cancel(orderId)).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(orderEventPublisher);
    }

    private OrderDomain givenOrder(OrderStatus status) {
        OrderDomain order = new OrderDomain(orderId, status, List.of(), Instant.now());
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        return order;
    }
}
