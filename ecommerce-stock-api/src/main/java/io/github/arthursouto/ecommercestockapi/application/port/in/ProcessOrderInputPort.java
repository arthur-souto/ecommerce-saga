package io.github.arthursouto.ecommercestockapi.application.port.in;

import io.github.arthursouto.ecommercestockapi.domain.model.OrderEventDomain;

public interface ProcessOrderInputPort {

    void processOrder(OrderEventDomain orderEventDomain);
}
