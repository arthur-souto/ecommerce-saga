package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.repository;

import io.github.arthursouto.ecommerceorderapi.application.port.out.OrderRepositoryOutputPort;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.data.SpringDataOrderRepository;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.out.persistence.mapper.OrderDocumentMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class OrderMongoRepository implements OrderRepositoryOutputPort {

    private final SpringDataOrderRepository springDataOrderRepository;

    public OrderMongoRepository(SpringDataOrderRepository springDataOrderRepository) {
        this.springDataOrderRepository = springDataOrderRepository;
    }

    @Override
    public OrderDomain save(OrderDomain order) {
        return OrderDocumentMapper.toDomain(
                springDataOrderRepository.save(OrderDocumentMapper.toDocument(order))
        );
    }

    @Override
    public Optional<OrderDomain> findById(UUID id) {
        return springDataOrderRepository.findById(id)
                .map(OrderDocumentMapper::toDomain);
    }

    @Override
    public Page<OrderDomain> findAll(Pageable pageable) {
        return springDataOrderRepository.findAll(pageable)
                .map(OrderDocumentMapper::toDomain);
    }
}
