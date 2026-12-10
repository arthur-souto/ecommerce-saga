package io.github.arthursouto.ecommercecatalogapi.application.port.out;

import java.util.function.Supplier;

public interface TransactionOutputPort {

    <T> T execute(Supplier<T> action);
}
