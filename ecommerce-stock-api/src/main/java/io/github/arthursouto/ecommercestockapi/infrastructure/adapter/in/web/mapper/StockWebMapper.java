package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.StockResponse;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.UpdateStockRequest;

import java.util.UUID;

public final class StockWebMapper {

    private StockWebMapper() {
    }

    public static UpdateStockCommand toCommand(UUID id, UpdateStockRequest request) {
        return new UpdateStockCommand(id, request.available());
    }

    public static StockResponse toResponse(StockDomain domain) {
        return new StockResponse(
                domain.id(),
                domain.name(),
                domain.sku(),
                domain.available(),
                domain.reserved(),
                domain.active()
        );
    }
}
