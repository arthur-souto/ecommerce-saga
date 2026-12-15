package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateOrderUseCaseTest {

    private final UUID productId = UUID.randomUUID();
    private final CreateOrderCommand command =
            new CreateOrderCommand(List.of(new CreateOrderItemCommand(productId, 10)));

    @Mock
    private OrderRepositoryOutputPort orderRepository;

    @Mock
    private OrderEventOutputPort orderEventPublisher;

    @Spy
    private DirectTransaction transaction;

    @InjectMocks
    private CreateOrderUseCase useCase;

    @Test
    void createsPendingOrderWithGeneratedId() {
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OrderDomain created = useCase.create(command);

        assertThat(created.id()).isNotNull();
        assertThat(created.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(created.createdAt()).isNotNull();
        assertThat(created.items()).hasSize(1);
        assertThat(created.items().getFirst().productId()).isEqualTo(productId);
        assertThat(created.items().getFirst().quantity()).isEqualTo(10);
        verify(orderRepository).save(created);
    }

    @Test
    void publishesOrderCreatedEventAfterSaving() {
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OrderDomain created = useCase.create(command);

        ArgumentCaptor<OrderEvent> event = ArgumentCaptor.forClass(OrderEvent.class);
        InOrder order = inOrder(orderRepository, orderEventPublisher);
        order.verify(orderRepository).save(created);
        order.verify(orderEventPublisher).publishOrderEvent(event.capture());
        assertThat(event.getValue().eventId()).isNotNull();
        assertThat(event.getValue().orderId()).isEqualTo(created.id());
        assertThat(event.getValue().typeOperation()).isEqualTo(TypeOperation.ORDER_CREATED);
        assertThat(event.getValue().items()).hasSize(1);
        assertThat(event.getValue().items().getFirst().productId()).isEqualTo(productId);
        assertThat(event.getValue().items().getFirst().quantity()).isEqualTo(10);
    }

    @Test
    void doesNotPublishEventWhenSaveFails() {
        when(orderRepository.save(any())).thenThrow(new IllegalStateException("database down"));

        assertThatThrownBy(() -> useCase.create(command))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(orderEventPublisher);
    }

    @Test
    void writesOnlyInsideTransaction() {
        doReturn(null).when(transaction).execute(any());

        useCase.create(command);

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(orderEventPublisher);
    }
}
