package io.github.arthursouto.ecommerceorderapi.application.port.out;

import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;

import java.util.UUID;

public interface ProcessedEventRepositoryOutputPort {

    void register(ProcessedEventDomain event);

    boolean existsByEventId(UUID eventId);
}
