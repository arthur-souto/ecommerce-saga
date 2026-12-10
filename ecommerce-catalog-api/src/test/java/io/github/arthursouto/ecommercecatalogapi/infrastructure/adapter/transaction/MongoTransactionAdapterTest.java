package io.github.arthursouto.ecommercecatalogapi.infrastructure.adapter.transaction;

import com.mongodb.MongoException;
import io.github.arthursouto.ecommercecatalogapi.domain.exceptions.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoTransactionAdapterTest {

    private final TransactionStatus status = new SimpleTransactionStatus();

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private MongoTransactionAdapter adapter;

    @Test
    void commitsAndReturnsActionResult() {
        when(transactionManager.getTransaction(any())).thenReturn(status);

        assertThat(adapter.execute(() -> "done")).isEqualTo("done");

        verify(transactionManager).commit(status);
    }

    @Test
    void rollsBackWhenActionFails() {
        when(transactionManager.getTransaction(any())).thenReturn(status);

        assertThatThrownBy(() -> adapter.execute(() -> {
            throw new IllegalStateException("failure");
        })).isInstanceOf(IllegalStateException.class);

        verify(transactionManager).rollback(status);
        verify(transactionManager, never()).commit(any());
    }

    @Test
    void translatesWriteConflictIntoConflictException() {
        when(transactionManager.getTransaction(any())).thenReturn(status);
        DataIntegrityViolationException failure =
                new DataIntegrityViolationException("write conflict", new MongoException(112, "WriteConflict"));

        assertThatThrownBy(() -> adapter.execute(() -> {
            throw failure;
        })).isInstanceOf(ConflictException.class);

        verify(transactionManager).rollback(status);
    }

    @Test
    void propagatesOtherDataAccessFailures() {
        when(transactionManager.getTransaction(any())).thenReturn(status);
        DataIntegrityViolationException failure =
                new DataIntegrityViolationException("other", new MongoException(121, "DocumentValidationFailure"));

        assertThatThrownBy(() -> adapter.execute(() -> {
            throw failure;
        })).isSameAs(failure);
    }
}
