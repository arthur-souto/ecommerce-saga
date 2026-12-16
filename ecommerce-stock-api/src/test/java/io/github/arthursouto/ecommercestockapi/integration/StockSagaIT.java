package io.github.arthursouto.ecommercestockapi.integration;

import io.github.arthursouto.ecommercestockapi.domain.model.ReservationStatus;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataReservationRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataStockRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "app.outbox.publish-delay=200")
@Import(ContainersConfig.class)
class StockSagaIT {

    private static final String PRODUCT_EVENTS = "product-events";
    private static final String ORDER_EVENTS = "order-events";
    private static final String STOCK_EVENTS = "stock-events";
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    @Autowired
    private SpringDataStockRepository stocks;

    @Autowired
    private SpringDataReservationRepository reservations;

    @Autowired
    private SpringDataProcessedEventRepository processedEvents;

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private KafkaContainer kafka;

    @BeforeEach
    void setUp() {
        stocks.deleteAll();
        reservations.deleteAll();
        processedEvents.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void createsEmptyStockForNewProduct() {
        UUID productId = UUID.randomUUID();

        send(PRODUCT_EVENTS, """
                {"eventId":"%s","productId":"%s","name":"Keyboard","sku":"KB-%s","eventType":"PRODUCT_CREATED"}
                """.formatted(UUID.randomUUID(), productId, productId).trim());

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(stocks.findById(productId)).hasValueSatisfying(stock -> {
            assertThat(stock.available()).isZero();
            assertThat(stock.reserved()).isZero();
        }));
    }

    @Test
    void reservesStockAndPublishesReservedEvent() {
        UUID productId = stockWith(10);
        UUID orderId = UUID.randomUUID();

        send(ORDER_EVENTS, orderCreated(UUID.randomUUID(), orderId, productId, 4));

        awaitReservation(orderId, ReservationStatus.RESERVED);
        assertStock(productId, 6, 4);
        assertThat(published(orderId)).singleElement().asString().contains("STOCK_RESERVED");
    }

    @Test
    void rejectsOrderWhenStockIsInsufficient() {
        UUID productId = stockWith(3);
        UUID orderId = UUID.randomUUID();

        send(ORDER_EVENTS, orderCreated(UUID.randomUUID(), orderId, productId, 4));

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(published(orderId)).singleElement().asString()
                .contains("STOCK_REJECTED", "INSUFFICIENT_STOCK"));
        assertStock(productId, 3, 0);
        assertThat(reservations.count()).isZero();
    }

    @Test
    void dropsReservedQuantityWhenOrderIsConfirmed() {
        UUID productId = stockWith(10);
        UUID orderId = reserve(productId, 4);

        send(ORDER_EVENTS, orderEvent(UUID.randomUUID(), orderId, "ORDER_CONFIRMED"));

        awaitReservation(orderId, ReservationStatus.CONFIRMED);
        assertStock(productId, 6, 0);
    }

    @Test
    void releasesStockWhenOrderIsCanceled() {
        UUID productId = stockWith(10);
        UUID orderId = reserve(productId, 4);

        send(ORDER_EVENTS, orderEvent(UUID.randomUUID(), orderId, "ORDER_CANCELED"));

        awaitReservation(orderId, ReservationStatus.CANCELED);
        assertStock(productId, 10, 0);
    }

    @Test
    void appliesRepeatedOrderEventOnlyOnce() {
        UUID productId = stockWith(10);
        UUID orderId = UUID.randomUUID();
        UUID nextOrderId = UUID.randomUUID();
        String event = orderCreated(UUID.randomUUID(), orderId, productId, 4);

        send(ORDER_EVENTS, event);
        send(ORDER_EVENTS, event);
        send(ORDER_EVENTS, orderCreated(UUID.randomUUID(), nextOrderId, productId, 1));

        awaitReservation(nextOrderId, ReservationStatus.RESERVED);
        assertStock(productId, 5, 5);
        assertThat(published(orderId)).hasSize(1);
    }

    @Test
    void sendsUnreadableOrderMessageToItsDlq() {
        assertSentToDlq(ORDER_EVENTS, "order-events-dlq");
    }

    @Test
    void sendsUnreadableProductMessageToItsDlq() {
        assertSentToDlq(PRODUCT_EVENTS, "product-events-dlq");
    }

    private void assertSentToDlq(String topic, String dlq) {
        String marker = "not-json-" + UUID.randomUUID();

        send(topic, marker);

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
                TopicProbe.messages(kafka.getBootstrapServers(), dlq, marker::equals))
                .containsExactly(marker));
    }

    private UUID stockWith(int available) {
        UUID productId = UUID.randomUUID();
        stocks.save(new StockDocument(productId, "Keyboard", "KB-" + productId, available, 0, true));
        return productId;
    }

    private UUID reserve(UUID productId, int quantity) {
        UUID orderId = UUID.randomUUID();
        send(ORDER_EVENTS, orderCreated(UUID.randomUUID(), orderId, productId, quantity));
        awaitReservation(orderId, ReservationStatus.RESERVED);
        return orderId;
    }

    private void send(String topic, String payload) {
        kafkaTemplate.send(topic, payload).join();
    }

    private static String orderCreated(UUID eventId, UUID orderId, UUID productId, int quantity) {
        return """
                {"eventId":"%s","orderId":"%s","occurredAt":"%s","typeOperation":"ORDER_CREATED","items":[{"productId":"%s","quantity":%d}]}
                """.formatted(eventId, orderId, Instant.now(), productId, quantity).trim();
    }

    private static String orderEvent(UUID eventId, UUID orderId, String type) {
        return """
                {"eventId":"%s","orderId":"%s","occurredAt":"%s","typeOperation":"%s","items":[]}
                """.formatted(eventId, orderId, Instant.now(), type).trim();
    }

    private void awaitReservation(UUID orderId, ReservationStatus status) {
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(reservations.findByOrderId(orderId))
                .map(ReservationDocument::status)
                .contains(status));
    }

    private void assertStock(UUID productId, int available, int reserved) {
        StockDocument stock = stocks.findById(productId).orElseThrow();
        assertThat(stock.available()).isEqualTo(available);
        assertThat(stock.reserved()).isEqualTo(reserved);
    }

    private List<String> published(UUID orderId) {
        return TopicProbe.messages(kafka.getBootstrapServers(), STOCK_EVENTS,
                value -> value.contains(orderId.toString()));
    }
}
