package io.github.arthursouto.ecommerceorderapi.application.command;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CreateOrderCommandValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidCommand() {
        CreateOrderCommand command = new CreateOrderCommand(List.of(new CreateOrderItemCommand(UUID.randomUUID(), 1)));

        assertThat(validator.validate(command)).isEmpty();
    }

    @Test
    void rejectsNullItems() {
        assertThat(validator.validate(new CreateOrderCommand(null))).hasSize(1);
    }

    @Test
    void rejectsEmptyItems() {
        assertThat(validator.validate(new CreateOrderCommand(List.of()))).hasSize(1);
    }

    @Test
    void rejectsItemWithoutProduct() {
        CreateOrderCommand command = new CreateOrderCommand(List.of(new CreateOrderItemCommand(null, 1)));

        assertThat(validator.validate(command)).hasSize(1);
    }

    @Test
    void rejectsItemWithZeroQuantity() {
        CreateOrderCommand command = new CreateOrderCommand(List.of(new CreateOrderItemCommand(UUID.randomUUID(), 0)));

        assertThat(validator.validate(command)).hasSize(1);
    }

    @Test
    void rejectsItemWithNegativeQuantity() {
        CreateOrderCommand command = new CreateOrderCommand(List.of(new CreateOrderItemCommand(UUID.randomUUID(), -3)));

        assertThat(validator.validate(command)).hasSize(1);
    }
}
