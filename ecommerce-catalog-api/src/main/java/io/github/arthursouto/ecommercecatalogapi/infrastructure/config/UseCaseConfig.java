package io.github.arthursouto.ecommercecatalogapi.infrastructure.config;

import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.QueryProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductEventProducer;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.ProductRepositoryOutputPort;
import io.github.arthursouto.ecommercecatalogapi.application.usecase.CreateProductUseCase;
import io.github.arthursouto.ecommercecatalogapi.application.usecase.DeleteProductUseCase;
import io.github.arthursouto.ecommercecatalogapi.application.usecase.QueryProductUseCase;
import io.github.arthursouto.ecommercecatalogapi.application.usecase.UpdateProductUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    public CreateProductInputPort createProductInputPort(ProductRepositoryOutputPort repository, ProductEventProducer productEventProducer) {
        return new CreateProductUseCase(repository, productEventProducer);
    }

    @Bean
    public UpdateProductInputPort updateProductInputPort(ProductRepositoryOutputPort repository, ProductEventProducer productEventProducer) {
        return new UpdateProductUseCase(repository, productEventProducer);
    }

    @Bean
    public DeleteProductInputPort deleteProductInputPort(ProductRepositoryOutputPort repository, ProductEventProducer productEventProducer) {
        return new DeleteProductUseCase(repository, productEventProducer);
    }

    @Bean
    public QueryProductInputPort queryProductInputPort(ProductRepositoryOutputPort repository) {
        return new QueryProductUseCase(repository);
    }
}
