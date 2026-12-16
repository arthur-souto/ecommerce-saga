package io.github.arthursouto.ecommerceorderapi.infrastructure.adapter.in.listener;

import io.github.arthursouto.ecommerceorderapi.application.port.in.OrderListenerInputPort;
import io.github.arthursouto.ecommerceorderapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEvent;
import io.github.arthursouto.ecommerceorderapi.domain.model.StockEventType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OrderListenerTest {

    @Mock
    private OrderListenerInputPort orderListenerInputPort;

    @InjectMocks
    private OrderListener orderListener;

    @Test
    void delegatesParsedEventToInputPort() {
        orderListener.listen("""
                {"eventId":"e781f135-096e-4588-a92d-4fd83f253b33","orderId":"941cdda2-4bb0-42c2-b49f-f856d408f713","occurredAt":"2026-12-16T01:25:26.882259Z","typeOperation":"STOCK_RESERVED","reason":null,"unavailableItems":[]}
                """);

        verify(orderListenerInputPort).listen(new StockEvent(
                UUID.fromString("e781f135-096e-4588-a92d-4fd83f253b33"),
                UUID.fromString("941cdda2-4bb0-42c2-b49f-f856d408f713"),
                Instant.parse("2026-12-16T01:25:26.882259Z"),
                StockEventType.STOCK_RESERVED,
                null,
                List.of()));
    }

    @Test
    void rejectsUnreadableMessage() {
        assertThrows(BusinessRuleException.class, () -> orderListener.listen("not-json"));

        verifyNoInteractions(orderListenerInputPort);
    }
}
