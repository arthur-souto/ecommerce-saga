package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryProductUseCaseTest {

    private final ProductDomain product =
            new ProductDomain(UUID.randomUUID(), "KB-001", "Keyboard", null, BigDecimal.TEN);

    @Mock
    private ProductRepositoryOutputPort repository;

    @InjectMocks
    private QueryProductUseCase useCase;

    @Test
    void findsById() {
        when(repository.findById(product.id())).thenReturn(Optional.of(product));

        assertThat(useCase.findById(product.id())).isEqualTo(product);
    }

    @Test
    void failsWhenIdDoesNotExist() {
        when(repository.findById(product.id())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.findById(product.id()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findsBySku() {
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(product));

        assertThat(useCase.findBySku("KB-001")).isEqualTo(product);
    }

    @Test
    void failsWhenSkuDoesNotExist() {
        when(repository.findBySku("KB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.findBySku("KB-404"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void returnsRequestedPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ProductDomain> page = new PageImpl<>(List.of(product), pageable, 1);
        when(repository.findAll(pageable)).thenReturn(page);

        assertThat(useCase.findAll(pageable)).isEqualTo(page);
    }
}
