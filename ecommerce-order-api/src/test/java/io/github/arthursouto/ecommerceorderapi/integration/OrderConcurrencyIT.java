package io.github.arthursouto.ecommerceorderapi.integration;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CancelOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEventType;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataOrderRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(ContainersConfig.class)
class OrderConcurrencyIT {

    private static final int TIMEOUT_SECONDS = 30;

    @Autowired
    private CreateOrderInputPort createOrder;

    @Autowired
    private CancelOrderInputPort cancelOrder;

    @Autowired
    private OrderListenerInputPort orderListener;

    @Autowired
    private TransactionalOutputPort transaction;

    @Autowired
    private SpringDataOrderRepository orders;

    @Autowired
    private SpringDataProcessedEventRepository processedEvents;

    @Autowired
    private OutboxRepository outbox;

    @MockitoSpyBean
    private OrderRepositoryOutputPort repository;

    @BeforeEach
    void setUp() {
        orders.deleteAll();
        processedEvents.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void rejectsOneSideWhenCancellationAndStockReservationOverlap() throws Exception {
        OrderDomain order = newOrder();
        StockEvent reserved = new StockEvent(UUID.randomUUID(), order.id(), Instant.now(),
                StockEventType.STOCK_RESERVED, null, List.of());
        readTogether(2);

        List<Throwable> failures = runConcurrently(List.of(
                () -> cancelOrder.cancel(order.id()),
                () -> {
                    orderListener.listen(reserved);
                    return null;
                }));

        assertThat(failures).singleElement().isInstanceOf(ConflictException.class);
        OrderStatus status = orders.findById(order.id()).orElseThrow().status();
        assertThat(status).isIn(OrderStatus.CONFIRMED, OrderStatus.CANCELLED);
        assertThat(events(order.id())).hasSize(2)
                .last().asString()
                .contains(status == OrderStatus.CONFIRMED ? "ORDER_CONFIRMED" : "ORDER_CANCELED");
        assertThat(processedEvents.count()).isEqualTo(status == OrderStatus.CONFIRMED ? 1 : 0);
    }

    @Test
    void rollsBackOrderAndOutboxTogether() {
        AtomicReference<UUID> orderId = new AtomicReference<>();

        assertThatThrownBy(() -> transaction.execute(() -> {
            orderId.set(newOrder().id());
            throw new IllegalStateException("failure after save");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(orders.count()).isZero();
        assertThat(events(orderId.get())).isEmpty();
    }

    private OrderDomain newOrder() {
        return createOrder.create(new CreateOrderCommand(
                List.of(new CreateOrderItemCommand(UUID.randomUUID(), 1))));
    }

    private List<String> events(UUID orderId) {
        return outbox.findAll().stream()
                .sorted(Comparator.comparing(OutboxDocument::createdAt))
                .map(OutboxDocument::payload)
                .filter(payload -> payload.contains(orderId.toString()))
                .toList();
    }

    private void readTogether(int parties) {
        CyclicBarrier barrier = new CyclicBarrier(parties);

        doAnswer(invocation -> {
            Object result = invocation.callRealMethod();
            barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return result;
        }).when(repository).findById(any());
    }

    private static List<Throwable> runConcurrently(List<Callable<Object>> actions) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(actions.size())) {
            List<Throwable> failures = new ArrayList<>();

            for (Future<Object> result : executor.invokeAll(actions, TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                try {
                    result.get();
                } catch (ExecutionException ex) {
                    failures.add(ex.getCause());
                }
            }
            return failures;
        }
    }
}
