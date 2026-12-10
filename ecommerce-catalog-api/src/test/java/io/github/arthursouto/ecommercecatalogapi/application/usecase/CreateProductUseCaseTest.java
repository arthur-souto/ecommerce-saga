package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateProductUseCaseTest {

    private final CreateProductCommand command =
            new CreateProductCommand("KB-001", "Keyboard", "Brown switches", new BigDecimal("349.90"));

    @Mock
    private ProductRepositoryOutputPort repository;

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
    void rejectsDuplicatedSku() {
        ProductDomain existing =
                new ProductDomain(UUID.randomUUID(), "KB-001", "Old", null, BigDecimal.TEN);
        when(repository.findBySku("KB-001")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> useCase.create(command))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("KB-001");

        verify(repository, never()).save(any());
    }
}
