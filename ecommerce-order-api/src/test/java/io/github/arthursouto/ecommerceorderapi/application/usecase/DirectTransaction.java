package io.github.arthursouto.ecommerceorderapi.application.usecase;

import io.github.arthursouto.ecommerceorderapi.application.port.out.TransactionalOutputPort;

import java.util.function.Supplier;

class DirectTransaction implements TransactionalOutputPort {

    @Override
    public <T> T execute(Supplier<T> action) {
        return action.get();
    }
}
