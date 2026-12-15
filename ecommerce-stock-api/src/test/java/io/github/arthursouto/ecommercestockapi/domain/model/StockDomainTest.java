package io.github.arthursouto.ecommercestockapi.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StockDomainTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void canReserveWhenActiveAndEnoughAvailable() {
        assertThat(new StockDomain(id, "Keyboard", "KB-001", 10, 0, true).canReserve(10)).isTrue();
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        assertThat(new StockDomain(id, "Keyboard", "KB-001", 10, 0, true).canReserve(11)).isFalse();
    }

    @Test
    void cannotReserveWhenInactive() {
        assertThat(new StockDomain(id, "Keyboard", "KB-001", 10, 0, false).canReserve(1)).isFalse();
    }

    @Test
    void reserveMovesQuantityFromAvailableToReserved() {
        StockDomain reserved = new StockDomain(id, "Keyboard", "KB-001", 10, 2, true).reserve(4);

        assertThat(reserved).isEqualTo(new StockDomain(id, "Keyboard", "KB-001", 6, 6, true));
    }
}
