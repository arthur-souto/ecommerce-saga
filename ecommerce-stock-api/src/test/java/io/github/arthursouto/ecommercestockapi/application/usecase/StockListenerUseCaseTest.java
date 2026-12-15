package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventType;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockListenerUseCaseTest {

    private static final UUID EVENT_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final String NAME = "Keyboard";
    private static final String SKU = "KB-001";

    @Mock
    private TransactionalOutputPort transactionalOutputPort;
    @Mock
    private ProcessedEventRepositoryOutputPort processedEventRepository;
    @Mock
    private StockRepositoryOutputPort stockRepository;

    private StockListenerUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new StockListenerUseCase(transactionalOutputPort, processedEventRepository, stockRepository);
    }

    private void runTransactionsInline() {
        when(transactionalOutputPort.execute(any())).thenAnswer(invocation -> {
            Supplier<?> action = invocation.getArgument(0);
            return action.get();
        });
    }

    private ProductEventDomain event(ProductEventType type) {
        return new ProductEventDomain(EVENT_ID, PRODUCT_ID, NAME, SKU, type);
    }

    @Test
    void shouldIgnoreEventWhenAlreadyProcessed() {
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(true);

        useCase.listen(event(ProductEventType.PRODUCT_CREATED));

        verifyNoInteractions(transactionalOutputPort, stockRepository);
        verify(processedEventRepository, never()).register(any());
    }

    @Test
    void shouldCreateStockWithZeroedQuantitiesWhenProductCreated() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);

        useCase.listen(event(ProductEventType.PRODUCT_CREATED));

        ArgumentCaptor<StockDomain> stockCaptor = ArgumentCaptor.forClass(StockDomain.class);
        verify(stockRepository).save(stockCaptor.capture());
        assertThat(stockCaptor.getValue()).isEqualTo(new StockDomain(PRODUCT_ID, NAME, SKU, 0, 0, true));
    }

    @Test
    void shouldRegisterProcessedEventBeforeSavingWhenProductCreated() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);

        useCase.listen(event(ProductEventType.PRODUCT_CREATED));

        ArgumentCaptor<ProcessedEventDomain> processedCaptor = ArgumentCaptor.forClass(ProcessedEventDomain.class);
        InOrder order = inOrder(processedEventRepository, stockRepository);
        order.verify(processedEventRepository).register(processedCaptor.capture());
        order.verify(stockRepository).save(any(StockDomain.class));
        assertThat(processedCaptor.getValue().eventId()).isEqualTo(EVENT_ID);
        assertThat(processedCaptor.getValue().processedAt()).isNotNull();
    }

    @Test
    void shouldUpdateStockWhenProductUpdated() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findById(PRODUCT_ID))
                .thenReturn(Optional.of(new StockDomain(PRODUCT_ID, "Old name", "OLD-SKU", 42, 7, false)));

        useCase.listen(event(ProductEventType.PRODUCT_UPDATED));

        ArgumentCaptor<StockDomain> stockCaptor = ArgumentCaptor.forClass(StockDomain.class);
        InOrder order = inOrder(processedEventRepository, stockRepository);
        order.verify(processedEventRepository).register(any(ProcessedEventDomain.class));
        order.verify(stockRepository).update(stockCaptor.capture());
        assertThat(stockCaptor.getValue()).isEqualTo(new StockDomain(PRODUCT_ID, NAME, SKU, 42, 7, false));
        verify(stockRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenStockNotFoundOnProductUpdated() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        when(stockRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        ProductEventDomain updated = event(ProductEventType.PRODUCT_UPDATED);

        assertThatThrownBy(() -> useCase.listen(updated))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(stockRepository, never()).update(any());
    }

    @Test
    void shouldDeleteStockWhenProductDeleted() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);

        useCase.listen(event(ProductEventType.PRODUCT_DELETED));

        InOrder order = inOrder(processedEventRepository, stockRepository);
        order.verify(processedEventRepository).register(any(ProcessedEventDomain.class));
        order.verify(stockRepository).deleteById(PRODUCT_ID);
    }

    @Test
    void shouldPropagateExceptionWhenStockNotFoundOnDelete() {
        runTransactionsInline();
        when(processedEventRepository.existsByEventId(EVENT_ID)).thenReturn(false);
        doThrow(new ResourceNotFoundException("Stock", PRODUCT_ID)).when(stockRepository).deleteById(PRODUCT_ID);

        ProductEventDomain deleted = event(ProductEventType.PRODUCT_DELETED);

        assertThatThrownBy(() -> useCase.listen(deleted))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
