package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.mapper;

import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.ProcessedEventDocument;

public final class ProcessedEventDocumentMapper {

    private ProcessedEventDocumentMapper() {
    }

    public static ProcessedEventDocument toDocument(ProcessedEventDomain event) {
        return new ProcessedEventDocument(event.eventId(), event.processedAt());
    }
}
