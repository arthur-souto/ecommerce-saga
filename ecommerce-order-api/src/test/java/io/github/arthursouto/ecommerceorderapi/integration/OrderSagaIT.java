package io.github.arthursouto.ecommerceorderapi.integration;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.QueryOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataOrderRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.kafka.KafkaContainer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.outbox.publish-delay=200")
@Import(ContainersConfig.class)
class OrderSagaIT {

    private static final String STOCK_EVENTS = "stock-events";
    private static final String STOCK_EVENTS_DLQ = "stock-events-dlq";
    private static final String ORDER_EVENTS = "order-events";
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    @Autowired
    private CreateOrderInputPort createOrder;

    @Autowired
    private QueryOrderInputPort queryOrder;

    @Autowired
    private SpringDataOrderRepository orders;

    @Autowired
    private SpringDataProcessedEventRepository processedEvents;

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private KafkaContainer kafka;

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        orders.deleteAll();
        processedEvents.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void publishesOrderCreated() {
        OrderDomain order = newOrder();

        assertThat(published(order, "ORDER_CREATED")).hasSize(1);
    }

    @Test
    void confirmsOrderAndPublishesConfirmationWhenStockIsReserved() {
        OrderDomain order = newOrder();

        send(stockEvent(UUID.randomUUID(), order.id(), "STOCK_RESERVED"));

        awaitStatus(order.id(), OrderStatus.CONFIRMED);
        assertThat(published(order, "ORDER_CONFIRMED")).hasSize(1);
    }

    @Test
    void cancelsOrderAndPublishesCancellationWhenStockIsRejected() {
        OrderDomain order = newOrder();

        send(stockEvent(UUID.randomUUID(), order.id(), "STOCK_REJECTED"));

        awaitStatus(order.id(), OrderStatus.CANCELLED);
        assertThat(published(order, "ORDER_CANCELED")).hasSize(1);
    }

    @Test
    void appliesRepeatedStockEventOnlyOnce() {
        OrderDomain order = newOrder();
        OrderDomain other = newOrder();
        String event = stockEvent(UUID.randomUUID(), order.id(), "STOCK_RESERVED");

        send(event);
        send(event);
        send(stockEvent(UUID.randomUUID(), other.id(), "STOCK_RESERVED"));

        awaitStatus(other.id(), OrderStatus.CONFIRMED);
        assertThat(published(order, "ORDER_CONFIRMED")).hasSize(1);
        assertThat(processedEvents.count()).isEqualTo(2);
    }

    @Test
    void sendsUnreadableMessageToDlq() {
        String marker = "not-json-" + UUID.randomUUID();

        send(marker);

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(
                TopicProbe.messages(kafka.getBootstrapServers(), STOCK_EVENTS_DLQ, marker::equals))
                .containsExactly(marker));
    }

    @Test
    void sendsEventOfUnknownOrderToDlqWithoutRegisteringIt() {
        UUID orderId = UUID.randomUUID();

        send(stockEvent(UUID.randomUUID(), orderId, "STOCK_RESERVED"));

        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(TopicProbe.messages(
                kafka.getBootstrapServers(), STOCK_EVENTS_DLQ, value -> value.contains(orderId.toString())))
                .hasSize(1));
        assertThat(processedEvents.count()).isZero();
    }

    @Test
    void servesOrdersOverHttpNewestFirst() throws Exception {
        OrderDomain older = newOrder();
        OrderDomain newer = newOrder();

        assertThat(queryOrder.findById(older.id()).status()).isEqualTo(OrderStatus.PENDING);

        HttpResponse<String> page = get("/api/v1/orders");
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("\"totalElements\":2");
        assertThat(page.body().indexOf(newer.id().toString()))
                .isLessThan(page.body().indexOf(older.id().toString()));

        assertThat(get("/api/v1/orders/" + older.id()).body()).contains(older.id().toString());
        assertThat(get("/api/v1/orders/" + UUID.randomUUID()).statusCode()).isEqualTo(404);
    }

    private OrderDomain newOrder() {
        return createOrder.create(new CreateOrderCommand(
                List.of(new CreateOrderItemCommand(UUID.randomUUID(), 2))));
    }

    private void send(String payload) {
        kafkaTemplate.send(STOCK_EVENTS, payload).join();
    }

    private static String stockEvent(UUID eventId, UUID orderId, String type) {
        return """
                {"eventId":"%s","orderId":"%s","occurredAt":"%s","typeOperation":"%s","reason":null,"unavailableItems":[]}
                """.formatted(eventId, orderId, Instant.now(), type).trim();
    }

    private void awaitStatus(UUID orderId, OrderStatus status) {
        await().atMost(TIMEOUT).untilAsserted(
                () -> assertThat(queryOrder.findById(orderId).status()).isEqualTo(status));
    }

    private List<String> published(OrderDomain order, String type) {
        return TopicProbe.messages(kafka.getBootstrapServers(), ORDER_EVENTS,
                value -> value.contains(order.id().toString()) && value.contains(type));
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
