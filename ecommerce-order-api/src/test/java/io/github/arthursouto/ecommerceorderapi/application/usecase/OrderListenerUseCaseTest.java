package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderEventOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEventType;
import io.github.arthursouto.ecommerceorderapi.domain.model.TypeOperation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderListenerUseCaseTest {

    @Mock
    private ProcessedEventRepositoryOutputPort processedEventRepository;

    @Mock
    private OrderRepositoryOutputPort orderRepository;

    @Mock
    private OrderEventOutputPort orderEventPublisher;

    private final StockEvent event = new StockEvent(
            UUID.randomUUID(), UUID.randomUUID(), Instant.now(),
            StockEventType.STOCK_RESERVED, null, List.of());

    private OrderListenerUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new OrderListenerUseCase(new DirectTransaction(), processedEventRepository,
                orderRepository, orderEventPublisher);
        lenient().when(orderRepository.save(any())).thenAnswer(returnsFirstArg());
    }

    @Test
    void registersNewEvent() {
        givenOrder(OrderStatus.PENDING);

        useCase.listen(event);

        ArgumentCaptor<ProcessedEventDomain> captor = ArgumentCaptor.forClass(ProcessedEventDomain.class);
        verify(processedEventRepository).register(captor.capture());
        assertThat(captor.getValue().eventId()).isEqualTo(event.eventId());
    }

    @Test
    void ignoresAlreadyProcessedEvent() {
        when(processedEventRepository.existsByEventId(event.eventId())).thenReturn(true);

        useCase.listen(event);

        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void ignoresConcurrentDuplicate() {
        givenOrder(OrderStatus.PENDING);
        doThrow(new DuplicateKeyException("duplicate")).when(processedEventRepository).register(any());

        assertThatCode(() -> useCase.listen(event)).doesNotThrowAnyException();
    }

    @Test
    void confirmsPendingOrderAndPublishesConfirmation() {
        OrderDomain order = givenOrder(OrderStatus.PENDING);

        useCase.listen(event);

        verify(orderRepository).save(order.withStatus(OrderStatus.CONFIRMED));
        ArgumentCaptor<OrderEvent> published = ArgumentCaptor.forClass(OrderEvent.class);
        verify(orderEventPublisher).publishOrderEvent(published.capture());
        assertThat(published.getValue().orderId()).isEqualTo(order.id());
        assertThat(published.getValue().typeOperation()).isEqualTo(TypeOperation.ORDER_CONFIRMED);
    }

    @Test
    void cancelsPendingOrderAndPublishesCancellationWhenStockIsRejected() {
        OrderDomain order = givenOrder(OrderStatus.PENDING);

        useCase.listen(new StockEvent(event.eventId(), event.orderId(), Instant.now(),
                StockEventType.STOCK_REJECTED, null, List.of()));

        verify(orderRepository).save(order.withStatus(OrderStatus.CANCELLED));
        ArgumentCaptor<OrderEvent> published = ArgumentCaptor.forClass(OrderEvent.class);
        verify(orderEventPublisher).publishOrderEvent(published.capture());
        assertThat(published.getValue().orderId()).isEqualTo(order.id());
        assertThat(published.getValue().typeOperation()).isEqualTo(TypeOperation.ORDER_CANCELED);
    }

    @Test
    void keepsStatusOfOrderThatIsNotPending() {
        givenOrder(OrderStatus.CANCELLED);

        useCase.listen(event);

        verify(orderRepository, never()).save(any());
        verify(processedEventRepository).register(any());
    }

    @Test
    void failsWithoutRegisteringWhenOrderDoesNotExist() {
        assertThatThrownBy(() -> useCase.listen(event)).isInstanceOf(ResourceNotFoundException.class);

        verify(processedEventRepository, never()).register(any());
    }

    private OrderDomain givenOrder(OrderStatus status) {
        OrderDomain order = new OrderDomain(event.orderId(), status, List.of(), Instant.now());
        when(orderRepository.findById(event.orderId())).thenReturn(Optional.of(order));
        return order;
    }
}
