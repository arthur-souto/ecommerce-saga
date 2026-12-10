package io.github.arthursouto.ecommercecatalogapi.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.mongodb.client.MongoDatabase;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoConnectionLoggerTest {

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private MongoDatabase database;

    @InjectMocks
    private MongoConnectionLogger logger;

    @Test
    void pingsDatabase() {
        when(mongoTemplate.getDb()).thenReturn(database);

        logger.verificarConexao();

        verify(mongoTemplate).executeCommand("{ ping: 1 }");
    }

    @Test
    void doesNotPropagateConnectionFailure() {
        when(mongoTemplate.executeCommand("{ ping: 1 }"))
                .thenThrow(new DataAccessResourceFailureException("down"));

        assertThatCode(logger::verificarConexao).doesNotThrowAnyException();
    }
}
