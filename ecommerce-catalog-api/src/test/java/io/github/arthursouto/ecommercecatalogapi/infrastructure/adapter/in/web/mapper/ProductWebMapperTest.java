package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.CreateProductRequest;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.ProductResponse;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.dto.UpdateProductRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductWebMapperTest {

    @Test
    void mapsCreateRequestToCommand() {
        CreateProductRequest request = new CreateProductRequest("KB-001", "Keyboard", "Brown", BigDecimal.TEN);

        assertThat(ProductWebMapper.toCommand(request))
                .isEqualTo(new CreateProductCommand("KB-001", "Keyboard", "Brown", BigDecimal.TEN));
    }

    @Test
    void mapsUpdateRequestToCommandUsingPathSku() {
        UpdateProductRequest request = new UpdateProductRequest("Keyboard", null, BigDecimal.TEN);

        assertThat(ProductWebMapper.toCommand("KB-001", request))
                .isEqualTo(new UpdateProductCommand("KB-001", "Keyboard", null, BigDecimal.TEN));
    }

    @Test
    void mapsDomainToResponse() {
        UUID id = UUID.randomUUID();
        ProductDomain domain = new ProductDomain(id, "KB-001", "Keyboard", "Brown", BigDecimal.TEN);

        assertThat(ProductWebMapper.toResponse(domain))
                .isEqualTo(new ProductResponse(id, "KB-001", "Keyboard", "Brown", BigDecimal.TEN));
    }
}
