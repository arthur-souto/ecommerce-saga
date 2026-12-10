package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteProductUseCaseTest {

    private final ProductDomain product =
            new ProductDomain(UUID.randomUUID(), "KB-001", "Keyboard", null, BigDecimal.TEN);

    @Mock
    private ProductRepositoryOutputPort repository;

    @Mock
    private ProductEventOutputPort productEventProducer;

    @Spy
    private DirectTransaction transaction;

    @InjectMocks
    private DeleteProductUseCase useCase;

    @Test
    void deletesByIdAndPublishesDeletedEvent() {
        when(repository.findById(product.id())).thenReturn(Optional.of(product));

        useCase.delete(product.id());

        InOrder order = inOrder(repository, productEventProducer);
        order.verify(repository).deleteById(product.id());
        assertDeletedEvent(order);
    }

    @Test
    void failsToDeleteUnknownId() {
        when(repository.findById(product.id())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.delete(product.id()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).deleteById(any());
        verifyNoInteractions(productEventProducer);
    }

    @Test
    void deletesBySkuAndPublishesDeletedEvent() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(product));

        useCase.deleteBySku("KB-001");

        InOrder order = inOrder(repository, productEventProducer);
        order.verify(repository).deleteBySku("KB-001");
        assertDeletedEvent(order);
    }

    @Test
    void failsToDeleteUnknownSku() {
        when(repository.findBySku("KB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.deleteBySku("KB-404"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).deleteBySku(any());
        verifyNoInteractions(productEventProducer);
    }

    @Test
    void deletesByIdOnlyInsideTransaction() {
        when(repository.findById(product.id())).thenReturn(Optional.of(product));
        doReturn(null).when(transaction).execute(any());

        useCase.delete(product.id());

        verify(repository, never()).deleteById(any());
        verifyNoInteractions(productEventProducer);
    }

    @Test
    void deletesBySkuOnlyInsideTransaction() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(product));
        doReturn(null).when(transaction).execute(any());

        useCase.deleteBySku("KB-001");

        verify(repository, never()).deleteBySku(any());
        verifyNoInteractions(productEventProducer);
    }

    private void assertDeletedEvent(InOrder order) {
        ArgumentCaptor<ProductEvent> event = ArgumentCaptor.forClass(ProductEvent.class);
        order.verify(productEventProducer).publishProductEvent(event.capture());
        assertThat(event.getValue().productId()).isEqualTo(product.id());
        assertThat(event.getValue().sku()).isEqualTo("KB-001");
        assertThat(event.getValue().eventType()).isEqualTo(EventType.PRODUCT_DELETED);
    }
}
