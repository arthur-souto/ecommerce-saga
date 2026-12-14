package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.out.persistence.transaction;

import com.mongodb.MongoException;
import io.github.arthursouto.ecommercestockapi.application.port.out.TransactionalOutputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.ConflictException;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class TransactionalAdapter implements TransactionalOutputPort {

    private static final int WRITE_CONFLICT = 112;

    TransactionTemplate transactionTemplate;

    public TransactionalAdapter(PlatformTransactionManager platformTransactionManager) {
        this.transactionTemplate = new TransactionTemplate(platformTransactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        try {
            return transactionTemplate.execute(status -> action.get());
        }
        catch (DataAccessException ex) {
            if (ex.getCause() instanceof MongoException cause && cause.getCode() == WRITE_CONFLICT) {
                throw new ConflictException("Concurrent modification, please retry");
            }
            throw ex;
        }

    }
}
