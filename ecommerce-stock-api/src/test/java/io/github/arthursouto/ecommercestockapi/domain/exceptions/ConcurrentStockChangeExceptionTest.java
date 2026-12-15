package io.github.arthursouto.ecommercestockapi.domain.exceptions;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrentStockChangeExceptionTest {

    @Test
    void shouldBeAConflictDomainExceptionWithTheProductId() {
        UUID productId = UUID.randomUUID();

        ConcurrentStockChangeException exception = new ConcurrentStockChangeException(productId);

        assertThat(exception)
                .isInstanceOf(ConflictException.class)
                .isInstanceOf(DomainException.class)
                .hasMessage("Stock changed concurrently for product " + productId);
    }
}
