package io.github.arthursouto.ecommercestockapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommercestockapi.application.port.in.StockListenerInputPort;
import io.github.arthursouto.ecommercestockapi.domain.exceptions.InvalidEventException;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventDomain;
import io.github.arthursouto.ecommercestockapi.domain.model.ProductEventType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StockListenerTest {

    @Mock
    private StockListenerInputPort stockListenerInputPort;

    @InjectMocks
    private StockCatalogListener listener;

    @Test
    void shouldParseMessageAndDelegateToUseCase() {
        UUID eventId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        String message = """
                {"eventId":"%s","productId":"%s","name":"Keyboard","sku":"KB-001","eventType":"PRODUCT_CREATED"}
                """.formatted(eventId, productId);

        listener.listen(message);

        verify(stockListenerInputPort).listen(
                new ProductEventDomain(eventId, productId, "Keyboard", "KB-001", ProductEventType.PRODUCT_CREATED)
        );
    }

    @Test
    void shouldThrowInvalidEventExceptionWhenMessageIsNotJson() {
        assertThatThrownBy(() -> listener.listen("not-a-json"))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(stockListenerInputPort);
    }

    @Test
    void shouldThrowInvalidEventExceptionWhenEventTypeIsUnknown() {
        String message = """
                {"eventId":"%s","productId":"%s","name":"Keyboard","sku":"KB-001","eventType":"UNKNOWN"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> listener.listen(message))
                .isInstanceOf(InvalidEventException.class);

        verifyNoInteractions(stockListenerInputPort);
    }
}
