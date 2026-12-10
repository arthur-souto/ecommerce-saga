package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.api;

import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.CreateProductRequest;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.ProductResponse;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.UpdateProductRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

@Tag(name = "Products", description = "Product catalog management")
@RequestMapping("/api/v1/products")
public interface ProductApi {

    @Operation(summary = "Create a product")
    @ApiResponse(responseCode = "201", description = "Product created")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "SKU already in use",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request);

    @Operation(summary = "List products with pagination")
    @ApiResponse(responseCode = "200", description = "Page of products")
    @GetMapping
    PagedModel<ProductResponse> findAll(@ParameterObject Pageable pageable);

    @Operation(summary = "Find a product by id")
    @ApiResponse(responseCode = "200", description = "Product found")
    @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    ProductResponse findById(@PathVariable("id") UUID id);

    @Operation(summary = "Find a product by SKU")
    @ApiResponse(responseCode = "200", description = "Product found")
    @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/sku/{sku}")
    ProductResponse findBySku(@PathVariable("sku") String sku);

    @Operation(summary = "Partially update a product by SKU")
    @ApiResponse(responseCode = "200", description = "Product updated")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent modification, retry the request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/sku/{sku}")
    ProductResponse update(@PathVariable("sku") String sku, @Valid @RequestBody UpdateProductRequest request);

    @Operation(summary = "Delete a product by id")
    @ApiResponse(responseCode = "204", description = "Product deleted")
    @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent modification, retry the request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable("id") UUID id);

    @Operation(summary = "Delete a product by SKU")
    @ApiResponse(responseCode = "204", description = "Product deleted")
    @ApiResponse(responseCode = "404", description = "Product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent modification, retry the request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/sku/{sku}")
    ResponseEntity<Void> deleteBySku(@PathVariable("sku") String sku);
}
