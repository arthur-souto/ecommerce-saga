package io.github.arthursouto.ecommercestockapi.application.port.out;

import io.github.arthursouto.ecommercestockapi.domain.model.StockEvent;

public interface StockEventOutputPort {

    void publishStockEvent(StockEvent event);
}
