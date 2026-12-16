package io.github.arthursouto.ecommercecatalogapi.integration;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.messaging.outbox.OutboxCleanupJob;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.data.SpringDataMongoRepository;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.kafka.KafkaContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "app.outbox.publish-delay=200",
                "app.outbox.max-attempts=3"
        })
@Import(ContainersConfig.class)
class ProductOutboxIT {

    private static final String TOPIC = "product-events";
    private static final String DLQ_TOPIC = "product-events-dlq";
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    private CreateProductInputPort createProduct;

    @Autowired
    private UpdateProductInputPort updateProduct;

    @Autowired
    private ProductRepositoryOutputPort productRepository;

    @Autowired
    private TransactionOutputPort transaction;

    @Autowired
    private SpringDataMongoRepository products;

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private OutboxCleanupJob cleanupJob;

    @Autowired
    private KafkaContainer kafka;

    private Admin admin;

    @BeforeEach
    void setUp() {
        admin = Admin.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()));
        products.deleteAll();
        outbox.deleteAll();
    }

    @AfterEach
    void tearDown() throws Exception {
        acceptMessagesOnMainTopic();
        admin.close();
    }

    @Test
    void publishesEventAndMarksItAsPublished() {
        String sku = newSku();

        create(sku);

        awaitOutbox(sku, documents -> assertThat(documents).singleElement()
                .satisfies(document -> assertThat(document.publishedAt()).isNotNull()));
        assertThat(messages(TOPIC, sku)).singleElement().asString().contains("PRODUCT_CREATED");
        assertThat(messages(DLQ_TOPIC, sku)).isEmpty();
    }

    @Test
    void sendsToDlqHoldsSameSkuAndReprocessesInOrder() throws Exception {
        String sku = newSku();
        rejectMessagesOnMainTopic();

        create(sku);

        awaitOutbox(sku, documents -> assertThat(documents).singleElement().satisfies(document -> {
            assertThat(document.attempts()).isEqualTo(3);
            assertThat(document.failedAt()).isNotNull();
            assertThat(document.publishedAt()).isNull();
            assertThat(document.lastError()).contains("RecordTooLargeException");
        }));
        assertThat(messages(DLQ_TOPIC, sku)).singleElement().asString().contains("PRODUCT_CREATED");

        updateProduct.update(new UpdateProductCommand(sku, null, null, BigDecimal.ONE));

        awaitOutbox(sku, documents -> {
            assertThat(documents).hasSize(2);
            assertThat(documents.get(1).failedAt()).isNotNull();
            assertThat(documents.get(1).lastError()).startsWith("Blocked");
        });
        assertThat(messages(TOPIC, sku)).isEmpty();

        acceptMessagesOnMainTopic();
        transaction.execute(() -> outbox.saveAll(documents(sku).stream().map(ProductOutboxIT::released).toList()));

        awaitOutbox(sku, documents -> assertThat(documents)
                .allSatisfy(document -> assertThat(document.publishedAt()).isNotNull()));
        List<String> published = messages(TOPIC, sku);
        assertThat(published).hasSize(2);
        assertThat(published.get(0)).contains("PRODUCT_CREATED");
        assertThat(published.get(1)).contains("PRODUCT_UPDATED");
    }

    @Test
    void rejectsDuplicatedSku() {
        String sku = newSku();
        create(sku);

        assertThatThrownBy(() -> create(sku)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> productRepository.save(product(sku))).isInstanceOf(ConflictException.class);
        assertThat(products.count()).isEqualTo(1);
        awaitOutbox(sku, documents -> assertThat(documents)
                .allSatisfy(document -> assertThat(document.publishedAt()).isNotNull()));
    }

    @Test
    void rollsBackProductWhenTransactionFails() {
        assertThatThrownBy(() -> transaction.execute(() -> {
            productRepository.save(product(newSku()));
            throw new IllegalStateException("failure after save");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(products.count()).isZero();
    }

    @Test
    void removesOnlyOldPublishedEvents() {
        Instant old = Instant.now().minus(8, ChronoUnit.DAYS);
        OutboxDocument oldPublished = document(old, old, null);
        OutboxDocument recentPublished = document(old, Instant.now(), null);
        OutboxDocument oldFailed = document(old, null, old);
        outbox.saveAll(List.of(oldPublished, recentPublished, oldFailed));

        cleanupJob.removePublishedEvents();

        assertThat(outbox.findAll()).extracting(OutboxDocument::id)
                .containsExactlyInAnyOrder(recentPublished.id(), oldFailed.id());
    }

    private ProductDomain create(String sku) {
        return createProduct.create(new CreateProductCommand(sku, "Keyboard", "Brown switches", BigDecimal.TEN));
    }

    private static ProductDomain product(String sku) {
        return new ProductDomain(UUID.randomUUID(), sku, "Keyboard", null, BigDecimal.TEN);
    }

    private static String newSku() {
        return "SKU-" + UUID.randomUUID();
    }

    private static OutboxDocument document(Instant createdAt, Instant publishedAt, Instant failedAt) {
        return new OutboxDocument(UUID.randomUUID(), newSku(), "{}", createdAt, publishedAt, 0, failedAt, null);
    }

    private static OutboxDocument released(OutboxDocument document) {
        return new OutboxDocument(document.id(), document.key(), document.payload(), document.createdAt(),
                null, 0, null, document.lastError());
    }

    private List<OutboxDocument> documents(String sku) {
        return outbox.findAll().stream()
                .filter(document -> document.key().equals(sku))
                .sorted(Comparator.comparing(OutboxDocument::createdAt))
                .toList();
    }

    private void awaitOutbox(String sku, Consumer<List<OutboxDocument>> assertion) {
        await().atMost(TIMEOUT).untilAsserted(() -> assertion.accept(documents(sku)));
    }

    private void rejectMessagesOnMainTopic() throws Exception {
        alterMainTopic(new AlterConfigOp(new ConfigEntry("max.message.bytes", "100"), AlterConfigOp.OpType.SET));
        awaitMaxMessageBytes("100");
    }

    private void acceptMessagesOnMainTopic() throws Exception {
        alterMainTopic(new AlterConfigOp(new ConfigEntry("max.message.bytes", ""), AlterConfigOp.OpType.DELETE));
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(maxMessageBytes()).isNotEqualTo("100"));
    }

    private void alterMainTopic(AlterConfigOp operation) throws Exception {
        Map<ConfigResource, Collection<AlterConfigOp>> changes = Map.of(mainTopic(), List.of(operation));
        admin.incrementalAlterConfigs(changes).all().get();
    }

    private void awaitMaxMessageBytes(String expected) {
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(maxMessageBytes()).isEqualTo(expected));
    }

    private String maxMessageBytes() throws Exception {
        return admin.describeConfigs(List.of(mainTopic())).all().get()
                .get(mainTopic())
                .get("max.message.bytes")
                .value();
    }

    private static ConfigResource mainTopic() {
        return new ConfigResource(ConfigResource.Type.TOPIC, TOPIC);
    }

    private List<String> messages(String topic, String key) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        try (KafkaConsumer<String, String> consumer =
                     new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(topic));
            List<String> values = new ArrayList<>();
            Instant deadline = Instant.now().plusSeconds(4);

            while (Instant.now().isBefore(deadline)) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(200))) {
                    if (key.equals(record.key())) {
                        values.add(record.value());
                    }
                }
            }
            return values;
        }
    }
}
