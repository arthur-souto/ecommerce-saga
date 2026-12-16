package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataOrderRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderDocument;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.document.OrderItemDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderMongoRepositoryTest {

    private final UUID id = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final Instant createdAt = Instant.now();
    private final OrderDomain domain = new OrderDomain(
            id, OrderStatus.PENDING, List.of(new OrderItemDomain(productId, 10)), createdAt);
    private final OrderDocument document = new OrderDocument(
            id, OrderStatus.PENDING, List.of(new OrderItemDocument(productId, 10)), createdAt);

    @Mock
    private SpringDataOrderRepository springDataOrderRepository;

    @InjectMocks
    private OrderMongoRepository repository;

    @Test
    void savesOrderAsDocumentAndReturnsDomain() {
        when(springDataOrderRepository.save(document)).thenReturn(document);

        assertThat(repository.save(domain)).isEqualTo(domain);
    }

    @Test
    void findsOrderById() {
        when(springDataOrderRepository.findById(id)).thenReturn(Optional.of(document));

        assertThat(repository.findById(id)).contains(domain);
    }

    @Test
    void mapsPageOfOrders() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(springDataOrderRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(document), pageable, 1));

        assertThat(repository.findAll(pageable).getContent()).containsExactly(domain);
    }

    @Test
    void propagatesPersistenceFailure() {
        when(springDataOrderRepository.save(document)).thenThrow(new IllegalStateException("database down"));

        assertThatThrownBy(() -> repository.save(domain)).isInstanceOf(IllegalStateException.class);
    }
}
