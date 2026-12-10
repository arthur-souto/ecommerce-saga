package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.CreateProductRequest;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.ProductResponse;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.UpdateProductRequest;

public final class ProductWebMapper {

    public static CreateProductCommand toCommand(CreateProductRequest request) {
        return new CreateProductCommand(
                request.sku(),
                request.name(),
                request.description(),
                request.price()
        );
    }

    public static UpdateProductCommand toCommand(String sku, UpdateProductRequest request) {
        return new UpdateProductCommand(
                sku,
                request.name(),
                request.description(),
                request.price()
        );
    }

    public static ProductResponse toResponse(ProductDomain domain) {
        return new ProductResponse(
                domain.id(),
                domain.sku(),
                domain.name(),
                domain.description(),
                domain.price()
        );
    }
}
