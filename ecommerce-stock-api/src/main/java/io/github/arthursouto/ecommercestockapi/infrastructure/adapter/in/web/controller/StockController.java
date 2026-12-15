package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.ecommercestockapi.application.port.in.QueryStockInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.in.UpdateStockInputPort;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.api.StockApi;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.StockResponse;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.UpdateStockRequest;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.mapper.StockWebMapper;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class StockController implements StockApi {

    private final QueryStockInputPort queryStock;
    private final UpdateStockInputPort updateStock;

    public StockController(QueryStockInputPort queryStock, UpdateStockInputPort updateStock) {
        this.queryStock = queryStock;
        this.updateStock = updateStock;
    }

    @Override
    public PagedModel<StockResponse> findAll(Pageable pageable) {
        return new PagedModel<>(queryStock.findAll(pageable).map(StockWebMapper::toResponse));
    }

    @Override
    public StockResponse findById(UUID id) {
        return StockWebMapper.toResponse(queryStock.findById(id));
    }

    @Override
    public StockResponse update(UUID id, UpdateStockRequest request) {
        return StockWebMapper.toResponse(updateStock.update(StockWebMapper.toCommand(id, request)));
    }
}
