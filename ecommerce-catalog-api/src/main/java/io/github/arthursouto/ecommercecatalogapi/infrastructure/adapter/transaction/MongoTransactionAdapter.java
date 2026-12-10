package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.transaction;

import com.mongodb.MongoException;
import io.github.arthursouto.ecommercecatalogapi.application.port.out.TransactionOutputPort;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class MongoTransactionAdapter implements TransactionOutputPort {

    private static final int WRITE_CONFLICT = 112;

    TransactionTemplate transactionTemplate;

    public MongoTransactionAdapter(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        try {
            return transactionTemplate.execute(status -> action.get());
        } catch (DataAccessException ex) {
            if (ex.getCause() instanceof MongoException cause && cause.getCode() == WRITE_CONFLICT) {
                throw new ConflictException("Concurrent modification, please retry");
            }
            throw ex;
        }
    }
}
