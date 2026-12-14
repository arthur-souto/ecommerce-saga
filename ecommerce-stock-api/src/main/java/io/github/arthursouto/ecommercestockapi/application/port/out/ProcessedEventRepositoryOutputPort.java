package io.github.arthursouto.ecommercestockapi.application.port.out;

import io.github.arthursouto.ecommercestockapi.domain.model.ProcessedEventDomain;

import java.util.UUID;

public interface ProcessedEventRepositoryOutputPort {

    void register(ProcessedEventDomain event);

    boolean existsByEventId(UUID eventId);
}
