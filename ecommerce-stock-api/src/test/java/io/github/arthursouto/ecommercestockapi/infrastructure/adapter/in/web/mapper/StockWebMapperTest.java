package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.StockResponse;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.UpdateStockRequest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StockWebMapperTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void shouldMapRequestToCommand() {
        assertThat(StockWebMapper.toCommand(id, new UpdateStockRequest(15)))
                .isEqualTo(new UpdateStockCommand(id, 15));
    }

    @Test
    void shouldMapDomainToResponse() {
        StockDomain domain = new StockDomain(id, "Keyboard", "KB-001", 10, 2, true);

        assertThat(StockWebMapper.toResponse(domain))
                .isEqualTo(new StockResponse(id, "Keyboard", "KB-001", 10, 2, true));
    }
}
