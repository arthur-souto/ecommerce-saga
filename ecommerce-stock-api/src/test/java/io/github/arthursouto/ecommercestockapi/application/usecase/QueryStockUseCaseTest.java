package io.github.arthursouto.ecommercestockapi.application.usecase;

import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryStockUseCaseTest {

    private final UUID id = UUID.randomUUID();
    private final StockDomain stock = new StockDomain(id, "Keyboard", "KB-001", 10, 2, true);

    @Mock
    private StockRepositoryOutputPort repository;

    @InjectMocks
    private QueryStockUseCase useCase;

    @Test
    void shouldReturnStockWhenFoundById() {
        when(repository.findById(id)).thenReturn(Optional.of(stock));

        assertThat(useCase.findById(id)).isEqualTo(stock);
    }

    @Test
    void shouldThrowWhenStockNotFoundById() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.findById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldReturnPageOfStocks() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<StockDomain> page = new PageImpl<>(List.of(stock), pageable, 1);
        when(repository.findAll(pageable)).thenReturn(page);

        assertThat(useCase.findAll(pageable)).isEqualTo(page);
    }
}
