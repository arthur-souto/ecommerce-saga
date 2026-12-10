package io.github.arthursouto.ecommercecatalogapi.infrastructure.config;

import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.QueryProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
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
    public CreateProductInputPort createProductInputPort(ProductRepositoryOutputPort repository) {
        return new CreateProductUseCase(repository);
    }

    @Bean
    public UpdateProductInputPort updateProductInputPort(ProductRepositoryOutputPort repository) {
        return new UpdateProductUseCase(repository);
    }

    @Bean
    public DeleteProductInputPort deleteProductInputPort(ProductRepositoryOutputPort repository) {
        return new DeleteProductUseCase(repository);
    }

    @Bean
    public QueryProductInputPort queryProductInputPort(ProductRepositoryOutputPort repository) {
        return new QueryProductUseCase(repository);
    }
}
