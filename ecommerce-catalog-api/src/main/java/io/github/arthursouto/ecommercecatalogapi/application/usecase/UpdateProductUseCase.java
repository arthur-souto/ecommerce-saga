package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.event.EventType;
import io.github.arthursouto.ecommercecatalogapi.application.mapper.ProductEventMapper;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;

public class UpdateProductUseCase implements UpdateProductInputPort {

    private final ProductRepositoryOutputPort repository;
    private final ProductEventOutputPort productEventProducer;
    private final TransactionOutputPort transactionOutputPort;

    public UpdateProductUseCase(ProductRepositoryOutputPort repository, ProductEventOutputPort productEventProducer, TransactionOutputPort transactionOutputPort) {
        this.repository = repository;
        this.productEventProducer = productEventProducer;
        this.transactionOutputPort = transactionOutputPort;
    }

    @Override
    public ProductDomain update(UpdateProductCommand command) {
        return transactionOutputPort.execute(() -> {
            ProductDomain current = repository.findBySku(command.sku())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", command.sku()));

            ProductDomain saved = repository.save(new ProductDomain(
                    current.id(),
                    current.sku(),
                    command.name() != null ? command.name() : current.name(),
                    command.description() != null ? command.description() : current.description(),
                    command.price() != null ? command.price() : current.price()
            ));

            productEventProducer.publishProductEvent(
                    ProductEventMapper.toEvent(saved, EventType.PRODUCT_UPDATED)
            );

            return saved;
        });
    }
}
