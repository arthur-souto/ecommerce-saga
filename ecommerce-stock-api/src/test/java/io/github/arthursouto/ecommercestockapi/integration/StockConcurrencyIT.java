package io.github.arthursouto.ecommercestockapi.integration;

import io.github.arthursouto.ecommercestockapi.application.port.in.ProcessOrderInputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventItemDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventType;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataReservationRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataStockRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(ContainersConfig.class)
class StockConcurrencyIT {

    private static final int TIMEOUT_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 50;

    @Autowired
    private ProcessOrderInputPort processOrder;

    @Autowired
    private SpringDataStockRepository stocks;

    @Autowired
    private SpringDataReservationRepository reservations;

    @Autowired
    private SpringDataProcessedEventRepository processedEvents;

    @Autowired
    private OutboxRepository outbox;

    @BeforeEach
    void setUp() {
        stocks.deleteAll();
        reservations.deleteAll();
        processedEvents.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void neverReservesMoreThanTheAvailableStock() throws Exception {
        UUID productId = stockWith(5);

        runConcurrently(IntStream.range(0, 12)
                .mapToObj(i -> order(UUID.randomUUID(), productId))
                .toList());

        StockDocument stock = stocks.findById(productId).orElseThrow();
        assertThat(stock.available()).isZero();
        assertThat(stock.reserved()).isEqualTo(5);
        assertThat(reservations.count()).isEqualTo(5);
        assertThat(processedEvents.count()).isEqualTo(12);
        assertThat(outbox.findAll())
                .filteredOn(event -> event.payload().contains("STOCK_REJECTED")
                        && event.payload().contains(productId.toString()))
                .hasSize(7);
    }

    @Test
    void reservesOnlyOnceWhenTheSameEventIsDeliveredConcurrently() throws Exception {
        UUID productId = stockWith(10);
        OrderEventDomain event = order(UUID.randomUUID(), productId);

        runConcurrently(List.of(event, event, event, event));

        assertThat(stocks.findById(productId).orElseThrow().reserved()).isEqualTo(1);
        assertThat(reservations.count()).isEqualTo(1);
        assertThat(outbox.findAll())
                .filteredOn(document -> document.payload().contains(event.orderId().toString()))
                .hasSize(1);
    }

    private UUID stockWith(int available) {
        UUID productId = UUID.randomUUID();
        stocks.save(new StockDocument(productId, "Keyboard", "KB-" + productId, available, 0, true));
        return productId;
    }

    private static OrderEventDomain order(UUID orderId, UUID productId) {
        return new OrderEventDomain(UUID.randomUUID(), orderId, Instant.now(), OrderEventType.ORDER_CREATED,
                List.of(new OrderEventItemDomain(productId, 1)));
    }

    private void runConcurrently(List<OrderEventDomain> events) throws Exception {
        List<Callable<Void>> actions = events.stream()
                .<Callable<Void>>map(event -> () -> processWithRetry(event))
                .toList();

        try (ExecutorService executor = Executors.newFixedThreadPool(actions.size())) {
            for (Future<Void> result : executor.invokeAll(actions, TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                try {
                    result.get();
                } catch (ExecutionException ex) {
                    throw new AssertionError("Order event was not processed", ex.getCause());
                }
            }
        }
    }

    private Void processWithRetry(OrderEventDomain event) throws InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                processOrder.processOrder(event);
                return null;
            } catch (ConflictException ex) {
                if (attempt == MAX_ATTEMPTS) {
                    throw ex;
                }
                Thread.sleep(20);
            }
        }
    }
}
