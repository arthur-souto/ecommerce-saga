package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.data.SpringDataMongoRepository;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.out.persistence.mapper.ProductDocumentMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ProductMongoRepository implements ProductRepositoryOutputPort {

    private final SpringDataMongoRepository springDataMongoRepository;

    public ProductMongoRepository(SpringDataMongoRepository springDataMongoRepository) {
        this.springDataMongoRepository = springDataMongoRepository;
    }

    @Override
    public ProductDomain save(ProductDomain product) {
        try {
            return ProductDocumentMapper.toDomain(
                    springDataMongoRepository.save(ProductDocumentMapper.toDocument(product))
            );
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Product already exists with sku: " + product.sku());
        }
    }

    @Override
    public Optional<ProductDomain> findById(UUID id) {
        return springDataMongoRepository.findById(id)
                .map(ProductDocumentMapper::toDomain);
    }

    @Override
    public Page<ProductDomain> findAll(Pageable pageable) {
        return springDataMongoRepository.findAll(pageable)
                .map(ProductDocumentMapper::toDomain);
    }

    @Override
    public Optional<ProductDomain> findBySku(String sku) {
        return springDataMongoRepository.findBySku(sku)
                .map(ProductDocumentMapper::toDomain);
    }

    @Override
    public void deleteBySku(String sku) {
        springDataMongoRepository.deleteBySku(sku);
    }

    @Override
    public void deleteById(UUID id) {
        springDataMongoRepository.deleteById(id);
    }
}
