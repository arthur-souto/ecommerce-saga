package io.github.arthursouto.ecommercecatalogapi.application.port.in;

import java.util.UUID;

public interface DeleteProductInputPort {

    void delete(UUID id);

    void deleteBySku(String sku);
}
