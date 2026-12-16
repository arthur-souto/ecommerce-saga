package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommerceorderapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.mapper.ProcessedEventDocumentMapper;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class ProcessedEventMongoRepository implements ProcessedEventRepositoryOutputPort {

    private final SpringDataProcessedEventRepository springDataProcessedEventRepository;

    public ProcessedEventMongoRepository(SpringDataProcessedEventRepository springDataProcessedEventRepository) {
        this.springDataProcessedEventRepository = springDataProcessedEventRepository;
    }

    @Override
    public void register(ProcessedEventDomain event) {
        springDataProcessedEventRepository.insert(ProcessedEventDocumentMapper.toDocument(event));
    }

    @Override
    public boolean existsByEventId(UUID eventId) {
        return springDataProcessedEventRepository.existsByEventId(eventId);
    }
}
