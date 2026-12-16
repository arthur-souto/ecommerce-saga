package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web;

import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderCommand;
import io.github.arthursouto.ecommerceorderapi.application.command.CreateOrderItemCommand;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CancelOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.CreateOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.application.port.in.QueryOrderInputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ConflictException;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderItemDomain;
import io.github.arthursouto.ecommerceorderapi.domain.model.OrderStatus;
import io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.web.controller.OrderController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String BASE_PATH = "/api/v1/orders";

    private final UUID orderId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final OrderDomain order = new OrderDomain(
            orderId, OrderStatus.PENDING, List.of(new OrderItemDomain(productId, 10)), Instant.now());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateOrderInputPort createOrder;

    @MockitoBean
    private CancelOrderInputPort cancelOrder;

    @MockitoBean
    private QueryOrderInputPort queryOrder;

    @Test
    void findsOrderById() throws Exception {
        when(queryOrder.findById(orderId)).thenReturn(order);

        mockMvc.perform(get(BASE_PATH + "/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void returns404ForUnknownOrder() throws Exception {
        when(queryOrder.findById(orderId)).thenThrow(new ResourceNotFoundException("Order", orderId));

        mockMvc.perform(get(BASE_PATH + "/{orderId}", orderId))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsOrdersNewestFirstByDefault() throws Exception {
        PageRequest newestFirst = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(queryOrder.findAll(newestFirst)).thenReturn(new PageImpl<>(List.of(order), newestFirst, 1));

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(orderId.toString()))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void cancelsOrder() throws Exception {
        when(cancelOrder.cancel(orderId)).thenReturn(order.withStatus(OrderStatus.CANCELLED));

        mockMvc.perform(post(BASE_PATH + "/{orderId}/cancel", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void returns404WhenCancelingUnknownOrder() throws Exception {
        when(cancelOrder.cancel(orderId)).thenThrow(new ResourceNotFoundException("Order", orderId));

        mockMvc.perform(post(BASE_PATH + "/{orderId}/cancel", orderId))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsCancellationWithInvalidOrderId() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/{orderId}/cancel", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cancelOrder);
    }

    @Test
    void createsOrder() throws Exception {
        when(createOrder.create(new CreateOrderCommand(List.of(new CreateOrderItemCommand(productId, 10)))))
                .thenReturn(order);

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"productId":"%s","quantity":10}]}
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.items[0].productId").value(productId.toString()))
                .andExpect(jsonPath("$.items[0].quantity").value(10));
    }

    @Test
    void rejectsItemWithoutProductAndWithInvalidQuantity() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"quantity":0}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[0].productId"))
                .andExpect(jsonPath("$.errors[1].field").value("items[0].quantity"));

        verifyNoInteractions(createOrder);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"items\":[]}", "{\"items\":null}"})
    void rejectsOrderWithoutItems(String body) throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items"));

        verifyNoInteractions(createOrder);
    }

    @Test
    void rejectsMalformedBody() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(createOrder);
    }

    @Test
    void translatesConflictInto409() throws Exception {
        when(createOrder.create(any())).thenThrow(new ConflictException("Concurrent modification, please retry"));

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"productId":"%s","quantity":1}]}
                                """.formatted(productId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Concurrent modification, please retry"));
    }

    @Test
    void translatesBusinessRuleInto422() throws Exception {
        when(createOrder.create(any())).thenThrow(new BusinessRuleException("Product event is too large to be published"));

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"productId":"%s","quantity":1}]}
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void hidesUnexpectedFailureDetails() throws Exception {
        when(createOrder.create(any())).thenThrow(new IllegalStateException("secret internals"));

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"productId":"%s","quantity":1}]}
                                """.formatted(productId)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Unexpected error"));
    }
}
