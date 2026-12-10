package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web;

import io.github.arthursouto.ecommercecatalogapi.application.command.CreateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.command.UpdateProductCommand;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.CreateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.DeleteProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.QueryProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.application.port.in.UpdateProductInputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercecatalogapi.domain.model.ProductDomain;
import io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.in.web.controller.ProductController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    private static final String BASE_PATH = "/api/v1/products";

    private final UUID id = UUID.randomUUID();
    private final ProductDomain product =
            new ProductDomain(id, "KB-001", "Keyboard", "Brown switches", new BigDecimal("349.90"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateProductInputPort createProduct;

    @MockitoBean
    private UpdateProductInputPort updateProduct;

    @MockitoBean
    private DeleteProductInputPort deleteProduct;

    @MockitoBean
    private QueryProductInputPort queryProduct;

    @Test
    void createsProduct() throws Exception {
        when(createProduct.create(
                new CreateProductCommand("KB-001", "Keyboard", "Brown switches", new BigDecimal("349.90"))))
                .thenReturn(product);

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"KB-001","name":"Keyboard","description":"Brown switches","price":349.90}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BASE_PATH + "/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.sku").value("KB-001"));
    }

    @Test
    void rejectsInvalidCreateRequest() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"","price":-1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[1].field").value("price"))
                .andExpect(jsonPath("$.errors[2].field").value("sku"));

        verifyNoInteractions(createProduct);
    }

    @Test
    void returnsConflictForDuplicatedSku() throws Exception {
        when(createProduct.create(any())).thenThrow(new ConflictException("Product already exists"));

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"KB-001","name":"Keyboard","price":10}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product already exists"));
    }

    @Test
    void listsProductsWithPagination() throws Exception {
        PageRequest pageable = PageRequest.of(1, 5);
        when(queryProduct.findAll(pageable)).thenReturn(new PageImpl<>(List.of(product), pageable, 6));

        mockMvc.perform(get(BASE_PATH).param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("KB-001"))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(6));
    }

    @Test
    void findsById() throws Exception {
        when(queryProduct.findById(id)).thenReturn(product);

        mockMvc.perform(get(BASE_PATH + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"));
    }

    @Test
    void returnsNotFoundForUnknownSku() throws Exception {
        when(queryProduct.findBySku("KB-404")).thenThrow(new ResourceNotFoundException("Product", "KB-404"));

        mockMvc.perform(get(BASE_PATH + "/sku/{sku}", "KB-404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found: KB-404"));
    }

    @Test
    void partiallyUpdatesProduct() throws Exception {
        when(updateProduct.update(new UpdateProductCommand("KB-001", null, null, BigDecimal.TEN)))
                .thenReturn(product);

        mockMvc.perform(patch(BASE_PATH + "/sku/{sku}", "KB-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price":10}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("KB-001"));
    }

    @Test
    void rejectsBlankNameOnUpdate() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/sku/{sku}", "KB-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        verifyNoInteractions(updateProduct);
    }

    @ParameterizedTest
    @CsvSource({"65, 10, sku", "10, 201, name"})
    void rejectsFieldsAboveSizeLimitOnCreate(int skuLength, int nameLength, String field) throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"%s","name":"%s","price":10}
                                """.formatted("s".repeat(skuLength), "n".repeat(nameLength))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field));

        verifyNoInteractions(createProduct);
    }

    @Test
    void acceptsFieldsAtSizeLimitOnCreate() throws Exception {
        when(createProduct.create(any())).thenReturn(product);

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"%s","name":"%s","price":10}
                                """.formatted("s".repeat(64), "n".repeat(200))))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsNameAboveSizeLimitOnUpdate() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/sku/{sku}", "KB-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted("n".repeat(201))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        verifyNoInteractions(updateProduct);
    }

    @Test
    void returnsConflictForConcurrentUpdate() throws Exception {
        when(updateProduct.update(any())).thenThrow(new ConflictException("Concurrent modification, please retry"));

        mockMvc.perform(patch(BASE_PATH + "/sku/{sku}", "KB-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price":10}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsConflictForConcurrentDelete() throws Exception {
        doThrow(new ConflictException("Concurrent modification, please retry"))
                .when(deleteProduct).deleteBySku("KB-001");

        mockMvc.perform(delete(BASE_PATH + "/sku/{sku}", "KB-001"))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsUnprocessableContentForBusinessRuleViolation() throws Exception {
        when(createProduct.create(any())).thenThrow(new BusinessRuleException("Product event is too large"));

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"KB-001","name":"Keyboard","price":10}
                                """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Product event is too large"));
    }

    @Test
    void deletesById() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/{id}", id))
                .andExpect(status().isNoContent());

        verify(deleteProduct).delete(id);
    }

    @Test
    void deletesBySku() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/sku/{sku}", "KB-001"))
                .andExpect(status().isNoContent());

        verify(deleteProduct).deleteBySku("KB-001");
    }

    @Test
    void returnsNotFoundWhenDeletingUnknownProduct() throws Exception {
        doThrow(new ResourceNotFoundException("Product", id)).when(deleteProduct).delete(id);

        mockMvc.perform(delete(BASE_PATH + "/{id}", id))
                .andExpect(status().isNotFound());
    }
}
