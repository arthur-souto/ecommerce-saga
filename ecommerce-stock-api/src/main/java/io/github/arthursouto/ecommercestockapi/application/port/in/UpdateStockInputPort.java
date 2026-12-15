package io.github.arthursouto.ecommercestockapi.application.port.in;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;

public interface UpdateStockInputPort {

    StockDomain update(UpdateStockCommand command);
}
