package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommercestockapi.application.port.out.StockRepositoryOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.data.SpringDataStockRepository;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.document.StockDocument;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.mapper.StockDocumentMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class StockMongoRepository implements StockRepositoryOutputPort {

    private final SpringDataStockRepository springDataStockRepository;
    private final MongoTemplate mongoTemplate;

    public StockMongoRepository(SpringDataStockRepository springDataStockRepository, MongoTemplate mongoTemplate) {
        this.springDataStockRepository = springDataStockRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public StockDomain save(StockDomain stock) {
        try {
            return StockDocumentMapper.toDomain(
                    springDataStockRepository.save(StockDocumentMapper.toDocument(stock))
            );
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Stock already exists with sku: " + stock.sku());
        }
    }

    @Override
    public StockDomain update(StockDomain stock) {
        if (!springDataStockRepository.existsById(stock.id())) {
            throw new ResourceNotFoundException("Stock", stock.id());
        }
        return save(stock);
    }

    @Override
    public void deleteById(UUID id) {
        if (!springDataStockRepository.existsById(id)) {
            throw new ResourceNotFoundException("Stock", id);
        }
        springDataStockRepository.deleteById(id);
    }

    @Override
    public Optional<StockDomain> findById(UUID id) {
        return springDataStockRepository.findById(id)
                .map(StockDocumentMapper::toDomain);
    }

    @Override
    public List<StockDomain> findByIds(List<UUID> ids) {
        return springDataStockRepository.findAllById(ids).stream()
                .map(StockDocumentMapper::toDomain)
                .toList();
    }

    @Override
    public Page<StockDomain> findAll(Pageable pageable) {
        return springDataStockRepository.findAll(pageable)
                .map(StockDocumentMapper::toDomain);
    }

    @Override
    public Page<StockDomain> findAllById(List<UUID> ids, Pageable pageable) {
        return springDataStockRepository.findByIdIn(ids, pageable)
                .map(StockDocumentMapper::toDomain);
    }

    @Override
    public boolean tryReserve(UUID productId, int quantity) {
        Query query = new Query(Criteria.where("_id").is(productId)
                .and("active").is(true)
                .and("available").gte(quantity)
        );

        Update update = new Update().inc("available", -quantity).inc("reserved", quantity);
        return mongoTemplate.updateFirst(query, update, StockDocument.class)
                .getModifiedCount() == 1;
    }

    @Override
    public boolean tryConfirmReservation(UUID productId, int quantity) {
        Query query = new Query(Criteria.where("_id").is(productId)
                .and("reserved").gte(quantity));
        Update update = new Update().inc("reserved", -quantity);

        return mongoTemplate.updateFirst(query, update, StockDocument.class)
                .getModifiedCount() == 1;
    }

    @Override
    public boolean tryReleaseReservation(UUID productId, int quantity) {
        Query query = new Query(Criteria.where("_id").is(productId)
                .and("reserved").gte(quantity));
        Update update = new Update().inc("reserved", -quantity).inc("available", quantity);

        return mongoTemplate.updateFirst(query, update, StockDocument.class)
                .getModifiedCount() == 1;
    }
}
