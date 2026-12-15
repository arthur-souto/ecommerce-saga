package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateStockUseCaseTest {

    private final UUID id = UUID.randomUUID();

    @Mock
    private StockRepositoryOutputPort repository;
    @Mock
    private TransactionalOutputPort transactionalOutputPort;

    private UpdateStockUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateStockUseCase(repository, transactionalOutputPort);
        when(transactionalOutputPort.execute(any())).thenAnswer(invocation -> {
            Supplier<?> action = invocation.getArgument(0);
            return action.get();
        });
    }

    @Test
    void shouldChangeOnlyAvailableQuantity() {
        when(repository.findById(id))
                .thenReturn(Optional.of(new StockDomain(id, "Keyboard", "KB-001", 10, 2, true)));
        when(repository.update(any(StockDomain.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockDomain result = useCase.update(new UpdateStockCommand(id, 50));

        assertThat(result).isEqualTo(new StockDomain(id, "Keyboard", "KB-001", 50, 2, true));
        verify(repository).update(result);
    }

    @Test
    void shouldThrowWhenStockNotFound() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.update(new UpdateStockCommand(id, 50)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).update(any());
    }
}
