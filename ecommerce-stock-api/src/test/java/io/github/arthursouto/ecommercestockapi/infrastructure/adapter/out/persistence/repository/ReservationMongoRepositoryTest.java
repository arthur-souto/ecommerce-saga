package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.result.UpdateResult;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationItemDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ReservationStatus;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataReservationRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.ReservationDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper.ReservationDocumentMapper;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationMongoRepositoryTest {

    private final UUID orderId = UUID.randomUUID();
    private final ReservationDomain reservation = new ReservationDomain(UUID.randomUUID(), orderId,
            ReservationStatus.RESERVED, List.of(new ReservationItemDomain(UUID.randomUUID(), 2)), Instant.now());

    @Mock
    private SpringDataReservationRepository springDataRepository;
    @Mock
    private MongoTemplate mongoTemplate;

    private ReservationMongoRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ReservationMongoRepository(springDataRepository, mongoTemplate);
    }

    @Test
    void translatesDuplicatedOrderIntoConflict() {
        when(springDataRepository.save(ReservationDocumentMapper.toDocument(reservation)))
                .thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> repository.save(reservation))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining(orderId.toString());
    }

    @Test
    void confirmsOnlyReservedReservation() {
        updateModifies(1);

        assertThat(repository.tryConfirm(orderId)).isTrue();
        assertStatusChange(ReservationStatus.CONFIRMED);
    }

    @Test
    void cancelsOnlyReservedReservation() {
        updateModifies(1);

        assertThat(repository.tryCancel(orderId)).isTrue();
        assertStatusChange(ReservationStatus.CANCELED);
    }

    @Test
    void reportsWhenNoReservationWasChanged() {
        updateModifies(0);

        assertThat(repository.tryConfirm(orderId)).isFalse();
        assertThat(repository.tryCancel(orderId)).isFalse();
    }

    private void updateModifies(long count) {
        when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(ReservationDocument.class)))
                .thenReturn(UpdateResult.acknowledged(count, count, null));
    }

    private void assertStatusChange(ReservationStatus status) {
        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<UpdateDefinition> update = ArgumentCaptor.forClass(UpdateDefinition.class);
        verify(mongoTemplate).updateFirst(query.capture(), update.capture(), eq(ReservationDocument.class));

        assertThat(query.getValue().getQueryObject())
                .containsEntry("orderId", orderId)
                .containsEntry("status", ReservationStatus.RESERVED);
        assertThat(update.getValue().getUpdateObject())
                .isEqualTo(new Document("$set", new Document("status", status)));
    }
}
