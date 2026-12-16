package io.github.arthursouto.ecommercestockapi.domain.exceptions;

import java.util.UUID;

public class ConcurrentReservationChangeException extends ConflictException {

    public ConcurrentReservationChangeException(UUID orderId) {
        super("Reservation changed concurrently for order " + orderId);
    }
}
