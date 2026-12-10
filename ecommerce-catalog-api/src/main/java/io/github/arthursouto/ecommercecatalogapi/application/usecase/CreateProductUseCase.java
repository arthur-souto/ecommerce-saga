package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.mapper.ProductEventMapper;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

import java.util.UUID;

public class CreateProductUseCase implements CreateProductInputPort {

    private final ProductRepositoryOutputPort repository;
    private final ProductEventOutputPort productEventProducer;
    private final TransactionOutputPort transactionOutputPort;

    public CreateProductUseCase(ProductRepositoryOutputPort repository, ProductEventOutputPort productEventProducer, TransactionOutputPort transactionOutputPort) {
        this.repository = repository;
        this.productEventProducer = productEventProducer;
        this.transactionOutputPort = transactionOutputPort;
    }

    @Override
    public ProductDomain create(CreateProductCommand command) {
        if (repository.findBySku(command.sku()).isPresent()) {
            throw new ConflictException("Product already exists with sku: " + command.sku());
        }

        return transactionOutputPort.execute(() -> {
            ProductDomain saved = repository.save(new ProductDomain(
                    UUID.randomUUID(),
                    command.sku(),
                    command.name(),
                    command.description(),
                    command.price()
            ));

            productEventProducer.publishProductEvent(
                    ProductEventMapper.toEvent(saved, EventType.PRODUCT_CREATED)
            );

            return saved;
        });
    }
}
