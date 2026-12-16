package io.github.arthursouto.ecommercecatalogapi.integration;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.data.SpringDataMongoRepository;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.OutboxDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.ProductDocument;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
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
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(ContainersConfig.class)
class ProductConcurrencyIT {

    private static final int TIMEOUT_SECONDS = 30;

    @Autowired
    private CreateProductInputPort createProduct;

    @Autowired
    private UpdateProductInputPort updateProduct;

    @Autowired
    private DeleteProductInputPort deleteProduct;

    @Autowired
    private SpringDataMongoRepository products;

    @Autowired
    private OutboxRepository outbox;

    @MockitoSpyBean
    private ProductRepositoryOutputPort repository;

    @BeforeEach
    void setUp() {
        products.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void createsOnlyOneProductWhenSameSkuIsCreatedConcurrently() throws Exception {
        String sku = newSku();
        readTogether(2);

        List<Throwable> failures = runConcurrently(List.of(
                () -> create(sku),
                () -> create(sku)));

        assertOneConflict(failures);
        assertThat(products.count()).isEqualTo(1);
        assertThat(eventTypes(sku)).containsExactly("PRODUCT_CREATED");
    }

    @Test
    void rejectsOneOfTwoOverlappingUpdatesInsteadOfLosingIt() throws Exception {
        String sku = newSku();
        create(sku);
        readTogether(2);

        List<Throwable> failures = runConcurrently(List.of(
                () -> updateProduct.update(new UpdateProductCommand(sku, "New name", null, null)),
                () -> updateProduct.update(new UpdateProductCommand(sku, null, null, BigDecimal.ONE))));

        assertOneConflict(failures);
        ProductDocument stored = stored(sku);
        boolean nameChanged = stored.name().equals("New name");
        boolean priceChanged = stored.price().compareTo(BigDecimal.ONE) == 0;
        assertThat(nameChanged ^ priceChanged).isTrue();
        assertThat(eventTypes(sku)).containsExactly("PRODUCT_CREATED", "PRODUCT_UPDATED");
    }

    @Test
    void keepsProductAndEventsConsistentWhenUpdateAndDeleteOverlap() throws Exception {
        String sku = newSku();
        create(sku);
        readTogether(2);

        List<Throwable> failures = runConcurrently(List.of(
                () -> updateProduct.update(new UpdateProductCommand(sku, "New name", null, null)),
                () -> delete(sku)));

        assertOneConflict(failures);
        boolean deleted = products.findBySku(sku).isEmpty();
        assertThat(eventTypes(sku))
                .containsExactly("PRODUCT_CREATED", deleted ? "PRODUCT_DELETED" : "PRODUCT_UPDATED");
    }

    @Test
    void publishesSingleDeletedEventWhenDeletesByIdAndSkuOverlap() throws Exception {
        String sku = newSku();
        UUID id = create(sku).id();
        readTogether(2);

        List<Throwable> failures = runConcurrently(List.of(
                () -> delete(sku),
                () -> {
                    deleteProduct.delete(id);
                    return null;
                }));

        assertOneConflict(failures);
        assertThat(products.count()).isZero();
        assertThat(eventTypes(sku)).containsExactly("PRODUCT_CREATED", "PRODUCT_DELETED");
    }

    @Test
    void recordsOneEventPerSuccessfulUpdateUnderContention() throws Exception {
        String sku = newSku();
        create(sku);

        List<Throwable> failures = runConcurrently(IntStream.rangeClosed(1, 10)
                .<Callable<Object>>mapToObj(price -> () -> updateProduct.update(
                        new UpdateProductCommand(sku, null, null, BigDecimal.valueOf(price))))
                .toList());

        assertThat(failures).hasSizeLessThan(10)
                .allSatisfy(failure -> assertThat(failure).isInstanceOf(ConflictException.class));
        assertThat(eventTypes(sku)).filteredOn("PRODUCT_UPDATED"::equals).hasSize(10 - failures.size());
    }

    @Test
    void doesNotConflictWhenDifferentProductsAreUpdatedConcurrently() throws Exception {
        List<String> skus = IntStream.range(0, 5).mapToObj(i -> newSku()).toList();
        skus.forEach(this::create);
        readTogether(skus.size());

        List<Throwable> failures = runConcurrently(skus.stream()
                .<Callable<Object>>map(sku -> () -> updateProduct.update(
                        new UpdateProductCommand(sku, "New name", null, null)))
                .toList());

        assertThat(failures).isEmpty();
        assertThat(products.findAll()).extracting(ProductDocument::name).containsOnly("New name");
        assertThat(outbox.findAll())
                .filteredOn(document -> skus.contains(document.key()))
                .hasSize(10);
    }

    private void readTogether(int parties) {
        CyclicBarrier barrier = new CyclicBarrier(parties);

        doAnswer(invocation -> awaitAfter(invocation.callRealMethod(), barrier))
                .when(repository).findBySku(any());
        doAnswer(invocation -> awaitAfter(invocation.callRealMethod(), barrier))
                .when(repository).findById(any());
    }

    private static Object awaitAfter(Object result, CyclicBarrier barrier) throws Exception {
        barrier.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return result;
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

    private static void assertOneConflict(List<Throwable> failures) {
        assertThat(failures).singleElement().isInstanceOf(ConflictException.class);
    }

    private ProductDomain create(String sku) {
        return createProduct.create(new CreateProductCommand(sku, "Keyboard", "Brown switches", BigDecimal.TEN));
    }

    private Object delete(String sku) {
        deleteProduct.deleteBySku(sku);
        return null;
    }

    private ProductDocument stored(String sku) {
        return products.findBySku(sku).orElseThrow();
    }

    private List<String> eventTypes(String sku) {
        return outbox.findAll().stream()
                .filter(document -> document.key().equals(sku))
                .sorted(Comparator.comparing(OutboxDocument::createdAt))
                .map(OutboxDocument::payload)
                .map(payload -> payload.replaceAll(".*\"eventType\":\"(\\w+)\".*", "$1"))
                .toList();
    }

    private static String newSku() {
        return "SKU-" + UUID.randomUUID();
    }
}
