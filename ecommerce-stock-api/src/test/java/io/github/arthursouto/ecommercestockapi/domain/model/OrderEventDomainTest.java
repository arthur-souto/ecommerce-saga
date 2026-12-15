package io.github.arthursouto.ecommercestockapi.domain.model;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderEventDomainTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    void shouldDeserializeOrderCreatedMessage() {
        String message = """
                {"eventId":"0277e14c-380d-4f4d-9130-4f37fdec0b34","orderId":"8190ec5d-7de7-46ce-8a5b-7b17c759cc40","occurredAt":"2026-12-15T18:15:46.670788Z","typeOperation":"ORDER_CREATED","items":[{"productId":"7d1e4f2a-8c3b-4e6d-a5f9-1b2c3d4e5f60","quantity":10}]}
                """;

        OrderEventDomain event = OBJECT_MAPPER.readValue(message, OrderEventDomain.class);

        assertThat(event).isEqualTo(new OrderEventDomain(
                UUID.fromString("0277e14c-380d-4f4d-9130-4f37fdec0b34"),
                UUID.fromString("8190ec5d-7de7-46ce-8a5b-7b17c759cc40"),
                Instant.parse("2026-12-15T18:15:46.670788Z"),
                OrderEventType.ORDER_CREATED,
                List.of(new OrderEventItemDomain(UUID.fromString("7d1e4f2a-8c3b-4e6d-a5f9-1b2c3d4e5f60"), 10))
        ));
    }
}
