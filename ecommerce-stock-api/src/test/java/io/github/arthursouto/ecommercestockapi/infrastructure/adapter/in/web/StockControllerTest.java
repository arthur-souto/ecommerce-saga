package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web;

import io.github.arthursouto.ecommercestockapi.application.command.UpdateStockCommand;
import io.github.arthursouto.ecommercestockapi.application.port.in.QueryStockInputPort;
import io.github.arthursouto.ecommercestockapi.application.port.in.UpdateStockInputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommercestockapi.domain.model.StockDomain;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.controller.StockController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StockController.class)
class StockControllerTest {

    private static final String BASE_PATH = "/api/v1/stocks";

    private final UUID id = UUID.randomUUID();
    private final StockDomain stock = new StockDomain(id, "Keyboard", "KB-001", 10, 2, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QueryStockInputPort queryStock;

    @MockitoBean
    private UpdateStockInputPort updateStock;

    @Test
    void listsStocks() throws Exception {
        when(queryStock.findAll(any())).thenReturn(new PageImpl<>(List.of(stock), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].available").value(10))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void findsStockById() throws Exception {
        when(queryStock.findById(id)).thenReturn(stock);

        mockMvc.perform(get(BASE_PATH + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.sku").value("KB-001"))
                .andExpect(jsonPath("$.reserved").value(2))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void returnsNotFoundWhenStockDoesNotExist() throws Exception {
        when(queryStock.findById(id)).thenThrow(new ResourceNotFoundException("Stock", id));

        mockMvc.perform(get(BASE_PATH + "/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returnsBadRequestWhenIdIsNotUuid() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesAvailableQuantity() throws Exception {
        when(updateStock.update(new UpdateStockCommand(id, 50)))
                .thenReturn(new StockDomain(id, "Keyboard", "KB-001", 50, 2, true));

        mockMvc.perform(patch(BASE_PATH + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(50))
                .andExpect(jsonPath("$.reserved").value(2));
    }

    @Test
    void rejectsNegativeAvailableQuantity() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("available"));

        verifyNoInteractions(updateStock);
    }

    @Test
    void rejectsMissingAvailableQuantity() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("available"));

        verifyNoInteractions(updateStock);
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingStock() throws Exception {
        when(updateStock.update(any())).thenThrow(new ResourceNotFoundException("Stock", id));

        mockMvc.perform(patch(BASE_PATH + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":5}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsConflictOnConcurrentModification() throws Exception {
        when(updateStock.update(any())).thenThrow(new ConflictException("Concurrent modification, please retry"));

        mockMvc.perform(patch(BASE_PATH + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":5}"))
                .andExpect(status().isConflict());
    }
}
