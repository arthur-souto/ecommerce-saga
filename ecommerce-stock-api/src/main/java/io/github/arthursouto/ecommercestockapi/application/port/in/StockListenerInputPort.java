package io.github.arthursouto.ecommercestockapi.application.port.in;

import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;

public interface StockListenerInputPort {

    void listen(ProductEventDomain eventDomain);
}
