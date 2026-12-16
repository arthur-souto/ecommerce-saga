package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.ReservationRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockEventOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConcurrentReservationChangeException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConcurrentStockChangeException;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventItemDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventType;
import io.github.arthursouto.ecommercestockapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationItemDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationStatus;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.StockEvent;
import io.github.arthursouto.ecommercestockapi.domain.model.StockEventType;
import io.github.arthursouto.ecommercestockapi.domain.model.StockRejectionReason;
import io.github.arthursouto.ecommercestockapi.domain.model.UnavailableItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessOrderUseCaseTest {

    private static final UUID EVENT_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID PRODUCT_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID PRODUCT_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Mock
    private TransactionalOutputPort transactionalOutputPort;
    @Mock
    private ProcessedEventRepositoryOutputPort processedEventRepository;
    @Mock
    private StockRepositoryOutputPort stockRepository;
    @Mock
    private ReservationRepositoryOutputPort reservationRepository;
    @Mock
    private StockEventOutputPort stockEventOutputPort;

    private ProcessOrderUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ProcessOrderUseCase(
                transactionalOutputPort, processedEventRepository, stockRepository, reservationRepository, stockEventOutputPort);
        when(transactionalOutputPort.execute(any())).thenAnswer(invocation -> {
            Supplier<?> action = invocation.getArgument(0);
            return action.get();
        });
    }

    private OrderEventDomain order(OrderEventItemDomain... items) {
        return new OrderEventDomain(EVENT_ID, ORDER_ID, Instant.now(), OrderEventType.ORDER_CREATED, List.of(items));
    }

    private StockDomain stock(UUID id, int available, int reserved, boolean active) {
        return new StockDomain(id, "Product", "SKU-" + id, available, reserved, active);
    }

    private StockEvent publishedEvent() {
        ArgumentCaptor<StockEvent> captor = ArgumentCaptor.forClass(StockEvent.class);
        verify(stockEventOutputPort).publishStockEvent(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldIgnoreOrderAlreadyProcessed() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(true);

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1)));

        verifyNoInteractions(stockRepository, reservationRepository, stockEventOutputPort);
        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void shouldReserveEachProductAtomicallyAndPublishReservedEvent() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(
                stock(PRODUCT_A, 10, 0, true),
                stock(PRODUCT_B, 5, 1, true)
        ));
        when(stockRepository.tryReserve(any(), anyInt())).thenReturn(true);

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 4), new OrderEventItemDomain(PRODUCT_B, 5)));

        verify(stockRepository).tryReserve(PRODUCT_A, 4);
        verify(stockRepository).tryReserve(PRODUCT_B, 5);
        verify(stockRepository, never()).update(any());

        ArgumentCaptor<ReservationDomain> reservation = ArgumentCaptor.forClass(ReservationDomain.class);
        verify(reservationRepository).save(reservation.capture());
        assertThat(reservation.getValue().orderId()).isEqualTo(ORDER_ID);
        assertThat(reservation.getValue().status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(reservation.getValue().items()).containsExactlyInAnyOrder(
                new ReservationItemDomain(PRODUCT_A, 4),
                new ReservationItemDomain(PRODUCT_B, 5)
        );

        StockEvent event = publishedEvent();
        assertThat(event.typeOperation()).isEqualTo(StockEventType.STOCK_RESERVED);
        assertThat(event.orderId()).isEqualTo(ORDER_ID);
        assertThat(event.reason()).isNull();
        assertThat(event.unavailableItems()).isEmpty();
    }

    @Test
    void shouldReserveProductsInAscendingIdOrderRegardlessOfItemOrder() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(
                stock(PRODUCT_A, 10, 0, true),
                stock(PRODUCT_B, 10, 0, true)
        ));
        when(stockRepository.tryReserve(any(), anyInt())).thenReturn(true);

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_B, 1), new OrderEventItemDomain(PRODUCT_A, 1)));

        InOrder order = inOrder(stockRepository);
        order.verify(stockRepository).tryReserve(PRODUCT_A, 1);
        order.verify(stockRepository).tryReserve(PRODUCT_B, 1);
    }

    @Test
    void shouldPublishReservedEventAfterReservationIsSavedAndRegisterProcessedEventLast() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, true)));
        when(stockRepository.tryReserve(PRODUCT_A, 1)).thenReturn(true);

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1)));

        InOrder order = inOrder(stockRepository, reservationRepository, stockEventOutputPort, processedEventRepository);
        order.verify(stockRepository).tryReserve(PRODUCT_A, 1);
        order.verify(reservationRepository).save(any(ReservationDomain.class));
        order.verify(stockEventOutputPort).publishStockEvent(any(StockEvent.class));
        order.verify(processedEventRepository).register(any(ProcessedEventDomain.class));
    }

    @Test
    void shouldSumQuantitiesOfRepeatedProducts() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, true)));
        when(stockRepository.tryReserve(PRODUCT_A, 5)).thenReturn(true);

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 3), new OrderEventItemDomain(PRODUCT_A, 2)));

        verify(stockRepository).tryReserve(PRODUCT_A, 5);
    }

    @Test
    void shouldFailWithoutSavingReservationWhenStockChangedConcurrently() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, true)));
        when(stockRepository.tryReserve(PRODUCT_A, 1)).thenReturn(false);

        OrderEventDomain order = order(new OrderEventItemDomain(PRODUCT_A, 1));

        assertThatThrownBy(() -> useCase.processOrder(order))
                .isInstanceOf(ConcurrentStockChangeException.class)
                .hasMessageContaining(PRODUCT_A.toString());
        verifyNoInteractions(reservationRepository, stockEventOutputPort);
        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void shouldStopReservingRemainingProductsWhenOneFails() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(
                stock(PRODUCT_A, 10, 0, true),
                stock(PRODUCT_B, 10, 0, true)
        ));
        when(stockRepository.tryReserve(PRODUCT_A, 1)).thenReturn(false);

        OrderEventDomain order = order(new OrderEventItemDomain(PRODUCT_A, 1), new OrderEventItemDomain(PRODUCT_B, 1));

        assertThatThrownBy(() -> useCase.processOrder(order)).isInstanceOf(ConcurrentStockChangeException.class);
        verify(stockRepository, never()).tryReserve(PRODUCT_B, 1);
    }

    @Test
    void shouldRejectWhenProductHasNoStock() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, true)));

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1), new OrderEventItemDomain(PRODUCT_B, 7)));

        StockEvent event = publishedEvent();
        assertThat(event.typeOperation()).isEqualTo(StockEventType.STOCK_REJECTED);
        assertThat(event.reason()).isEqualTo(StockRejectionReason.PRODUCT_NOT_FOUND);
        assertThat(event.unavailableItems()).containsExactly(new UnavailableItem(PRODUCT_B, 7, 0));
        verify(stockRepository, never()).tryReserve(any(), anyInt());
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void shouldRejectWhenStockIsInsufficient() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(
                stock(PRODUCT_A, 10, 0, true),
                stock(PRODUCT_B, 3, 0, true)
        ));

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1), new OrderEventItemDomain(PRODUCT_B, 10)));

        StockEvent event = publishedEvent();
        assertThat(event.typeOperation()).isEqualTo(StockEventType.STOCK_REJECTED);
        assertThat(event.reason()).isEqualTo(StockRejectionReason.INSUFFICIENT_STOCK);
        assertThat(event.unavailableItems()).containsExactly(new UnavailableItem(PRODUCT_B, 10, 3));
        verify(stockRepository, never()).tryReserve(any(), anyInt());
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void shouldRejectWhenStockIsInactive() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, false)));

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1)));

        assertThat(publishedEvent().reason()).isEqualTo(StockRejectionReason.INSUFFICIENT_STOCK);
    }

    @Test
    void shouldRegisterProcessedEventEvenWhenOrderIsRejected() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of());

        useCase.processOrder(order(new OrderEventItemDomain(PRODUCT_A, 1)));

        ArgumentCaptor<ProcessedEventDomain> processed = ArgumentCaptor.forClass(ProcessedEventDomain.class);
        verify(processedEventRepository).register(processed.capture());
        assertThat(processed.getValue().eventId()).isEqualTo(EVENT_ID);
    }

    private OrderEventDomain canceledOrder() {
        return new OrderEventDomain(EVENT_ID, ORDER_ID, Instant.now(), OrderEventType.ORDER_CANCELED, List.of());
    }

    private ReservationDomain reservation(ReservationStatus status) {
        return new ReservationDomain(UUID.randomUUID(), ORDER_ID, status, List.of(
                new ReservationItemDomain(PRODUCT_B, 2),
                new ReservationItemDomain(PRODUCT_A, 1)
        ), Instant.now());
    }

    @Test
    void shouldCancelReservationAndReleaseStockInAscendingIdOrder() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.RESERVED)));
        when(reservationRepository.tryCancel(ORDER_ID)).thenReturn(true);
        when(stockRepository.tryReleaseReservation(any(), anyInt())).thenReturn(true);

        useCase.processOrder(canceledOrder());

        InOrder order = inOrder(reservationRepository, stockRepository, processedEventRepository);
        order.verify(reservationRepository).tryCancel(ORDER_ID);
        order.verify(stockRepository).tryReleaseReservation(PRODUCT_A, 1);
        order.verify(stockRepository).tryReleaseReservation(PRODUCT_B, 2);
        order.verify(processedEventRepository).register(any(ProcessedEventDomain.class));
    }

    @Test
    void shouldIgnoreCancellationWithoutReservation() {
        when(reservationRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());

        useCase.processOrder(canceledOrder());

        verify(reservationRepository, never()).tryCancel(any());
        verifyNoInteractions(stockRepository);
        verify(processedEventRepository).register(any(ProcessedEventDomain.class));
    }

    @Test
    void shouldIgnoreCancellationOfConfirmedReservation() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.CONFIRMED)));

        useCase.processOrder(canceledOrder());

        verify(reservationRepository, never()).tryCancel(any());
        verifyNoInteractions(stockRepository);
    }

    @Test
    void shouldNotReleaseStockWhenReservationChangedConcurrently() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.RESERVED)));
        when(reservationRepository.tryCancel(ORDER_ID)).thenReturn(false);
        OrderEventDomain order = canceledOrder();

        assertThatThrownBy(() -> useCase.processOrder(order))
                .isInstanceOf(ConcurrentReservationChangeException.class);
        verifyNoInteractions(stockRepository);
        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void shouldFailCancellationWithoutRegisteringWhenStockCannotBeReleased() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.RESERVED)));
        when(reservationRepository.tryCancel(ORDER_ID)).thenReturn(true);
        when(stockRepository.tryReleaseReservation(PRODUCT_A, 1)).thenReturn(false);
        OrderEventDomain order = canceledOrder();

        assertThatThrownBy(() -> useCase.processOrder(order))
                .isInstanceOf(ConcurrentStockChangeException.class);
        verify(processedEventRepository, never()).register(any());
    }

    private OrderEventDomain confirmedOrder() {
        return new OrderEventDomain(EVENT_ID, ORDER_ID, Instant.now(), OrderEventType.ORDER_CONFIRMED, List.of());
    }

    @Test
    void shouldConfirmReservationAndDropReservedQuantityInAscendingIdOrder() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.RESERVED)));
        when(reservationRepository.tryConfirm(ORDER_ID)).thenReturn(true);
        when(stockRepository.tryConfirmReservation(any(), anyInt())).thenReturn(true);

        useCase.processOrder(confirmedOrder());

        InOrder order = inOrder(reservationRepository, stockRepository, processedEventRepository);
        order.verify(reservationRepository).tryConfirm(ORDER_ID);
        order.verify(stockRepository).tryConfirmReservation(PRODUCT_A, 1);
        order.verify(stockRepository).tryConfirmReservation(PRODUCT_B, 2);
        order.verify(processedEventRepository).register(any(ProcessedEventDomain.class));
    }

    @Test
    void shouldIgnoreConfirmationOfCanceledReservation() {
        when(reservationRepository.findByOrderId(ORDER_ID))
                .thenReturn(Optional.of(reservation(ReservationStatus.CANCELED)));

        useCase.processOrder(confirmedOrder());

        verify(reservationRepository, never()).tryConfirm(any());
        verifyNoInteractions(stockRepository);
    }

    @Test
    void shouldFailConfirmationWithoutRegisteringWhenReservationDoesNotExist() {
        when(reservationRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.empty());
        OrderEventDomain order = confirmedOrder();

        assertThatThrownBy(() -> useCase.processOrder(order)).isInstanceOf(BusinessRuleException.class);
        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void shouldSwallowDataIntegrityViolationWhenEventWasProcessedConcurrently() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findByIds(any())).thenReturn(List.of(stock(PRODUCT_A, 10, 0, true)));
        when(stockRepository.tryReserve(PRODUCT_A, 1)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("duplicate eventId"))
                .when(processedEventRepository).register(any(ProcessedEventDomain.class));

        OrderEventDomain order = order(new OrderEventItemDomain(PRODUCT_A, 1));

        assertThatCode(() -> useCase.processOrder(order)).doesNotThrowAnyException();
    }
}
