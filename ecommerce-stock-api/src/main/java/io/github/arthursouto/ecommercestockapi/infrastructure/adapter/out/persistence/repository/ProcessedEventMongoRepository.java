package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercestockapi.application.port.out.ProcessedEventRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper.ProcessedEventDocumentMapper;
import org.springframework.dao.DuplicateKeyException;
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
        try {
            springDataProcessedEventRepository.insert(ProcessedEventDocumentMapper.toDocument(event));
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Event already processed: " + event.eventId());
        }
    }

    @Override
    public boolean existsByEventId(UUID eventId) {
        return springDataProcessedEventRepository.existsByEventId(eventId);
    }
}
