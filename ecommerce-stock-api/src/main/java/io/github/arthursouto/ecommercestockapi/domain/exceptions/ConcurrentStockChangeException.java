package io.github.arthursouto.ecommercestockapi.domain.exceptions;

import java.util.UUID;

public class ConcurrentStockChangeException extends ConflictException {

    public ConcurrentStockChangeException(UUID productId) {
        super("Stock changed concurrently for product " + productId);
    }
}
