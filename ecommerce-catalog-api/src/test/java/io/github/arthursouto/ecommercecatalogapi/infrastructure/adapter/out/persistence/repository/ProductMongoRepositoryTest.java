package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.data.SpringDataMongoRepository;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.document.ProductDocument;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductMongoRepositoryTest {

    private final UUID id = UUID.randomUUID();
    private final ProductDomain domain =
            new ProductDomain(id, "KB-001", "Keyboard", null, BigDecimal.TEN);
    private final ProductDocument document =
            new ProductDocument(id, "KB-001", "Keyboard", null, BigDecimal.TEN);

    @Mock
    private SpringDataMongoRepository springDataMongoRepository;

    @InjectMocks
    private ProductMongoRepository repository;

    @Test
    void savesProductAsDocument() {
        when(springDataMongoRepository.save(document)).thenReturn(document);

        assertThat(repository.save(domain)).isEqualTo(domain);
    }

    @Test
    void translatesDuplicatedSkuIntoConflictException() {
        when(springDataMongoRepository.save(document)).thenThrow(new DuplicateKeyException("E11000"));

        assertThatThrownBy(() -> repository.save(domain))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("KB-001");
    }

    @Test
    void findsById() {
        when(springDataMongoRepository.findById(id)).thenReturn(Optional.of(document));

        assertThat(repository.findById(id)).contains(domain);
    }

    @Test
    void findsBySku() {
        when(springDataMongoRepository.findBySku("KB-001")).thenReturn(Optional.of(document));

        assertThat(repository.findBySku("KB-001")).contains(domain);
    }

    @Test
    void mapsPageOfDocuments() {
        Pageable pageable = PageRequest.of(0, 10);
        when(springDataMongoRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(document), pageable, 1));

        assertThat(repository.findAll(pageable).getContent()).containsExactly(domain);
    }

    @Test
    void deletesById() {
        repository.deleteById(id);

        verify(springDataMongoRepository).deleteById(id);
    }

    @Test
    void deletesBySku() {
        repository.deleteBySku("KB-001");

        verify(springDataMongoRepository).deleteBySku("KB-001");
    }
}
