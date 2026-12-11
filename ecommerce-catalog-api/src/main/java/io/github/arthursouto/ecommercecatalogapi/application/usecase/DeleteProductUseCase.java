package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.mapper.ProductEventMapper;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

import java.util.UUID;

public class DeleteProductUseCase implements DeleteProductInputPort {

    private final ProductRepositoryOutputPort repository;
    private final ProductEventOutputPort productEventProducer;
    private final TransactionOutputPort transactionOutputPort;

    public DeleteProductUseCase(ProductRepositoryOutputPort repository, ProductEventOutputPort productEventProducer, TransactionOutputPort transactionOutputPort) {
        this.repository = repository;
        this.productEventProducer = productEventProducer;
        this.transactionOutputPort = transactionOutputPort;
    }

    @Override
    public void delete(UUID id) {
        transactionOutputPort.execute(() -> {
            ProductDomain find = repository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", id));

            repository.deleteById(id);

            productEventProducer.publishProductEvent(
                    ProductEventMapper.toEvent(find, EventType.PRODUCT_DELETED)
            );
            return  null;
        });

    }

    @Override
    public void deleteBySku(String sku) {
        transactionOutputPort.execute(() -> {
            ProductDomain find = repository.findBySku(sku)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", sku));


            repository.deleteBySku(sku);
            productEventProducer.publishProductEvent(
                    ProductEventMapper.toEvent(find, EventType.PRODUCT_DELETED)
            );
            return null;
        });
    }
}
