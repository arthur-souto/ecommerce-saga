package io.github.arthursouto.ecommercecatalogapi.application.usecase;

import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;

import java.util.function.Supplier;

class DirectTransaction implements TransactionOutputPort {

    @Override
    public <T> T execute(Supplier<T> action) {
        return action.get();
    }
}
