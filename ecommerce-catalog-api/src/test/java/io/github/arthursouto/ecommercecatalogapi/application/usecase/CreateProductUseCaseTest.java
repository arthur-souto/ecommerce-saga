package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.event.ProductEvent;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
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
class CreateProductUseCaseTest {

    private final CreateProductCommand command =
            new CreateProductCommand("KB-001", "Keyboard", "Brown switches", new BigDecimal("349.90"));

    @Mock
    private ProductRepositoryOutputPort repository;

    @Mock
    private ProductEventOutputPort productEventProducer;

    @Spy
    private DirectTransaction transaction;

    @InjectMocks
    private CreateProductUseCase useCase;

    @Test
    void createsProductWithGeneratedId() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ProductDomain created = useCase.create(command);

        assertThat(created.id()).isNotNull();
        assertThat(created.sku()).isEqualTo("KB-001");
        assertThat(created.name()).isEqualTo("Keyboard");
        assertThat(created.description()).isEqualTo("Brown switches");
        assertThat(created.price()).isEqualByComparingTo("349.90");
        verify(repository).save(created);
    }

    @Test
    void publishesCreatedEventAfterSaving() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ProductDomain created = useCase.create(command);

        ArgumentCaptor<ProductEvent> event = ArgumentCaptor.forClass(ProductEvent.class);
        InOrder order = inOrder(repository, productEventProducer);
        order.verify(repository).save(created);
        order.verify(productEventProducer).publishProductEvent(event.capture());
        assertThat(event.getValue().eventId()).isNotNull();
        assertThat(event.getValue().productId()).isEqualTo(created.id());
        assertThat(event.getValue().sku()).isEqualTo("KB-001");
        assertThat(event.getValue().name()).isEqualTo("Keyboard");
        assertThat(event.getValue().eventType()).isEqualTo(EventType.PRODUCT_CREATED);
    }

    @Test
    void rejectsDuplicatedSku() {
        ProductDomain existing =
                new ProductDomain(UUID.randomUUID(), "KB-001", "Old", null, BigDecimal.TEN);
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> useCase.create(command))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("KB-001");

        verify(repository, never()).save(any());
        verifyNoInteractions(productEventProducer);
    }

    @Test
    void doesNotPublishEventWhenSaveFails() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.empty());
        when(repository.save(any())).thenThrow(new IllegalStateException("database down"));

        assertThatThrownBy(() -> useCase.create(command))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(productEventProducer);
    }

    @Test
    void writesOnlyInsideTransaction() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.empty());
        doReturn(null).when(transaction).execute(any());

        useCase.create(command);

        verify(repository, never()).save(any());
        verifyNoInteractions(productEventProducer);
    }
}
