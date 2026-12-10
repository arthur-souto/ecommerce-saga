package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.QueryProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.api.ProductApi;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.CreateProductRequest;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.ProductResponse;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.UpdateProductRequest;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.mapper.ProductWebMapper;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
public class ProductController implements ProductApi {

    private final CreateProductInputPort createProduct;
    private final UpdateProductInputPort updateProduct;
    private final DeleteProductInputPort deleteProduct;
    private final QueryProductInputPort queryProduct;

    public ProductController(CreateProductInputPort createProduct,
                             UpdateProductInputPort updateProduct,
                             DeleteProductInputPort deleteProduct,
                             QueryProductInputPort queryProduct) {
        this.createProduct = createProduct;
        this.updateProduct = updateProduct;
        this.deleteProduct = deleteProduct;
        this.queryProduct = queryProduct;
    }

    @Override
    public ResponseEntity<ProductResponse> create(CreateProductRequest request) {
        ProductResponse response = ProductWebMapper.toResponse(
                createProduct.create(ProductWebMapper.toCommand(request))
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @Override
    public PagedModel<ProductResponse> findAll(Pageable pageable) {
        return new PagedModel<>(queryProduct.findAll(pageable).map(ProductWebMapper::toResponse));
    }

    @Override
    public ProductResponse findById(UUID id) {
        return ProductWebMapper.toResponse(queryProduct.findById(id));
    }

    @Override
    public ProductResponse findBySku(String sku) {
        return ProductWebMapper.toResponse(queryProduct.findBySku(sku));
    }

    @Override
    public ProductResponse update(String sku, UpdateProductRequest request) {
        return ProductWebMapper.toResponse(
                updateProduct.update(ProductWebMapper.toCommand(sku, request))
        );
    }

    @Override
    public ResponseEntity<Void> delete(UUID id) {
        deleteProduct.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> deleteBySku(String sku) {
        deleteProduct.deleteBySku(sku);
        return ResponseEntity.noContent().build();
    }
}
