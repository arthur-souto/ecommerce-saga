package io.github.arthursouto.ecommercestockapi.application.port.out;

import java.util.function.Supplier;

public interface TransactionalOutputPort {

    <T> T execute(Supplier<T> action);
}
