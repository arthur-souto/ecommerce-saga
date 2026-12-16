package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.result.UpdateResult;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataStockRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockMongoRepositoryTest {

    private final UUID id = UUID.randomUUID();
    private final StockDomain stock = new StockDomain(id, "Keyboard", "KB-001", 10, 2, true);
    private final StockDocument document = new StockDocument(id, "Keyboard", "KB-001", 10, 2, true);

    @Mock
    private SpringDataStockRepository springDataStockRepository;
    @Mock
    private MongoTemplate mongoTemplate;

    private StockMongoRepository repository;

    @BeforeEach
    void setUp() {
        repository = new StockMongoRepository(springDataStockRepository, mongoTemplate);
    }

    @Test
    void shouldSaveStock() {
        when(springDataStockRepository.save(document)).thenReturn(document);

        assertThat(repository.save(stock)).isEqualTo(stock);
    }

    @Test
    void shouldThrowConflictWhenSkuAlreadyExists() {
        when(springDataStockRepository.save(document)).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> repository.save(stock))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("KB-001");
    }

    @Test
    void shouldUpdateExistingStock() {
        when(springDataStockRepository.existsById(id)).thenReturn(true);
        when(springDataStockRepository.save(document)).thenReturn(document);

        assertThat(repository.update(stock)).isEqualTo(stock);
    }

    @Test
    void shouldNotUpdateMissingStock() {
        when(springDataStockRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> repository.update(stock)).isInstanceOf(ResourceNotFoundException.class);
        verify(springDataStockRepository, never()).save(any());
    }

    @Test
    void shouldDeleteExistingStock() {
        when(springDataStockRepository.existsById(id)).thenReturn(true);

        repository.deleteById(id);

        verify(springDataStockRepository).deleteById(id);
    }

    @Test
    void shouldNotDeleteMissingStock() {
        when(springDataStockRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> repository.deleteById(id)).isInstanceOf(ResourceNotFoundException.class);
        verify(springDataStockRepository, never()).deleteById(any());
    }

    @Test
    void shouldFindStocksByIds() {
        when(springDataStockRepository.findAllById(List.of(id))).thenReturn(List.of(document));

        assertThat(repository.findByIds(List.of(id))).containsExactly(stock);
    }

    @Test
    void shouldReturnEmptyListWhenNoStockMatchesTheIds() {
        when(springDataStockRepository.findAllById(List.of(id))).thenReturn(List.of());

        assertThat(repository.findByIds(List.of(id))).isEmpty();
    }

    @Test
    void shouldReserveWhenTheConditionalUpdateModifiesTheStock() {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(StockDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        assertThat(repository.tryReserve(id, 4)).isTrue();
    }

    @Test
    void shouldNotReserveWhenTheConditionalUpdateModifiesNothing() {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(StockDocument.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));

        assertThat(repository.tryReserve(id, 4)).isFalse();
    }

    @Test
    void shouldFilterByIdActiveAndEnoughAvailableWhenReserving() {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(StockDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        repository.tryReserve(id, 4);

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).updateFirst(query.capture(), any(UpdateDefinition.class), eq(StockDocument.class));
        Document filter = query.getValue().getQueryObject();
        assertThat(filter.get("_id")).isEqualTo(id);
        assertThat(filter.get("active")).isEqualTo(true);
        assertThat(filter.get("available")).isEqualTo(new Document("$gte", 4));
    }

    @Test
    void shouldMoveQuantityFromAvailableToReservedWhenReserving() {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(StockDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        repository.tryReserve(id, 4);

        ArgumentCaptor<UpdateDefinition> update = ArgumentCaptor.forClass(UpdateDefinition.class);
        verify(mongoTemplate).updateFirst(any(Query.class), update.capture(), eq(StockDocument.class));
        assertThat(update.getValue().getUpdateObject())
                .isEqualTo(new Document("$inc", new Document("available", -4).append("reserved", 4)));
    }

    @Test
    void shouldDropReservedQuantityWhenConfirming() {
        updateModifiesStock();

        assertThat(repository.tryConfirmReservation(id, 4)).isTrue();
        assertThat(capturedUpdate()).isEqualTo(new Document("$inc", new Document("reserved", -4)));
    }

    @Test
    void shouldGiveQuantityBackWhenReleasing() {
        updateModifiesStock();

        assertThat(repository.tryReleaseReservation(id, 4)).isTrue();
        assertThat(capturedUpdate())
                .isEqualTo(new Document("$inc", new Document("reserved", -4).append("available", 4)));
    }

    private void updateModifiesStock() {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(StockDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
    }

    private Document capturedUpdate() {
        ArgumentCaptor<UpdateDefinition> update = ArgumentCaptor.forClass(UpdateDefinition.class);
        verify(mongoTemplate).updateFirst(any(Query.class), update.capture(), eq(StockDocument.class));
        return update.getValue().getUpdateObject();
    }
}
