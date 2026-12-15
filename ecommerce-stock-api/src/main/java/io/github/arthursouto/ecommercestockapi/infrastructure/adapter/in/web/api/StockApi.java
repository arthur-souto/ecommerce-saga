package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.api;

import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.StockResponse;
import io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.web.dto.UpdateStockRequest;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

@Tag(name = "Stocks", description = "Stock management")
@RequestMapping("/api/v1/stocks")
public interface StockApi {

    @Operation(summary = "List stocks with pagination")
    @ApiResponse(responseCode = "200", description = "Page of stocks")
    @GetMapping
    PagedModel<StockResponse> findAll(@ParameterObject Pageable pageable);

    @Operation(summary = "Find a stock by id")
    @ApiResponse(responseCode = "200", description = "Stock found")
    @ApiResponse(responseCode = "404", description = "Stock not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    StockResponse findById(@PathVariable("id") UUID id);

    @Operation(summary = "Update the available quantity of a stock")
    @ApiResponse(responseCode = "200", description = "Stock updated")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Stock not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent modification, retry the request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/{id}")
    StockResponse update(@PathVariable("id") UUID id, @Valid @RequestBody UpdateStockRequest request);
}
