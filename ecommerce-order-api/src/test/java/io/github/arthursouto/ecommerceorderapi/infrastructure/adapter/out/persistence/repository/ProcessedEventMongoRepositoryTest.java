package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommerceorderapi.domain.model.ProcessedEventDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataProcessedEventRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.ProcessedEventDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessedEventMongoRepositoryTest {

    private final ProcessedEventDomain event = new ProcessedEventDomain(UUID.randomUUID(), Instant.now());
    private final ProcessedEventDocument document = new ProcessedEventDocument(event.eventId(), event.processedAt());

    @Mock
    private SpringDataProcessedEventRepository springDataRepository;

    @InjectMocks
    private ProcessedEventMongoRepository repository;

    @Test
    void insertsEventSoThatDuplicatesFail() {
        repository.register(event);

        verify(springDataRepository).insert(document);
    }

    @Test
    void letsDuplicateKeyPropagate() {
        when(springDataRepository.insert(document)).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> repository.register(event)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void tellsWhetherEventExists() {
        when(springDataRepository.existsByEventId(event.eventId())).thenReturn(true);

        assertThat(repository.existsByEventId(event.eventId())).isTrue();
    }
}
