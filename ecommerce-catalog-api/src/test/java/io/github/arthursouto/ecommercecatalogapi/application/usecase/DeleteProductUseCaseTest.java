package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteProductUseCaseTest {

    private final ProductDomain product =
            new ProductDomain(UUID.randomUUID(), "KB-001", "Keyboard", null, BigDecimal.TEN);

    @Mock
    private ProductRepositoryOutputPort repository;

    @InjectMocks
    private DeleteProductUseCase useCase;

    @Test
    void deletesById() {
        when(repository.findById(product.id())).thenReturn(Optional.of(product));

        useCase.delete(product.id());

        verify(repository).deleteById(product.id());
    }

    @Test
    void failsToDeleteUnknownId() {
        when(repository.findById(product.id())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.delete(product.id()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).deleteById(any());
    }

    @Test
    void deletesBySku() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(product));

        useCase.deleteBySku("KB-001");

        verify(repository).deleteBySku("KB-001");
    }

    @Test
    void failsToDeleteUnknownSku() {
        when(repository.findBySku("KB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.deleteBySku("KB-404"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).deleteBySku(any());
    }
}
