package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.doReturn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateProductUseCaseTest {

    private final ProductDomain current =
            new ProductDomain(UUID.randomUUID(), "KB-001", "Keyboard", "Brown switches", new BigDecimal("349.90"));

    @Mock
    private ProductRepositoryOutputPort repository;

    @Mock
    private ProductEventOutputPort productEventProducer;

    @Spy
    private DirectTransaction transaction;

    @InjectMocks
    private UpdateProductUseCase useCase;

    @Test
    void replacesProvidedFieldsKeepingIdAndSku() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(current));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ProductDomain updated = useCase.update(
                new UpdateProductCommand("KB-001", "New name", "Red switches", BigDecimal.TEN));

        assertThat(updated).isEqualTo(
                new ProductDomain(current.id(), "KB-001", "New name", "Red switches", BigDecimal.TEN));
    }

    @Test
    void keepsCurrentValuesWhenFieldsAreNull() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(current));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ProductDomain updated = useCase.update(new UpdateProductCommand("KB-001", null, null, null));

        assertThat(updated).isEqualTo(current);
    }

    @Test
    void publishesUpdatedEventWithNewData() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(current));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        useCase.update(new UpdateProductCommand("KB-001", "New name", null, null));

        ArgumentCaptor<ProductEvent> event = ArgumentCaptor.forClass(ProductEvent.class);
        verify(productEventProducer).publishProductEvent(event.capture());
        assertThat(event.getValue().productId()).isEqualTo(current.id());
        assertThat(event.getValue().sku()).isEqualTo("KB-001");
        assertThat(event.getValue().name()).isEqualTo("New name");
        assertThat(event.getValue().eventType()).isEqualTo(EventType.PRODUCT_UPDATED);
    }

    @Test
    void failsWhenProductDoesNotExist() {
        when(repository.findBySku("KB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.update(new UpdateProductCommand("KB-404", "Name", null, null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("KB-404");

        verify(repository, never()).save(any());
        verifyNoInteractions(productEventProducer);
    }

    @Test
    void writesOnlyInsideTransaction() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(current));
        doReturn(null).when(transaction).execute(any());

        useCase.update(new UpdateProductCommand("KB-001", "New name", null, null));

        verify(repository, never()).save(any());
        verifyNoInteractions(productEventProducer);
    }
}
