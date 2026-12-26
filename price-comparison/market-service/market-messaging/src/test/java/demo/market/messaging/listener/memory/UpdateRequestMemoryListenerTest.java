package demo.market.messaging.listener.memory;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.messaging.exception.MarketMessagingException;
import demo.market.messaging.mapper.UpdateMessagingDataMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpdateRequestMemoryListenerTest {
    @Test
    void preservesCorrelationAndRejectsUnreadableDirection() {
        var port = mock(MarketMessageListener.class);
        var listener = new UpdateRequestMemoryListener(port, new UpdateMessagingDataMapper());
        var id = UUID.randomUUID();
        var flow = UUID.randomUUID();
        var saga = UUID.randomUUID();
        var payload = new MarketMessages.CancellationRequest(id);
        assertThrows(MarketMessagingException.class, () ->
                listener.cancel(new MessageEnvelope<>(UUID.randomUUID(), flow, null, payload)));
        var bad = new MarketMessages.UpdateRequest(id, UUID.randomUUID(), UUID.randomUUID(),
                "시장", "UNKNOWN", BigDecimal.ONE, 3, Instant.EPOCH, Instant.EPOCH.plusSeconds(5));
        assertThrows(MarketMessagingException.class, () ->
                listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, bad)));
        verifyNoInteractions(port);
        listener.cancel(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, payload));
        verify(port).cancelUpdate(new MarketMessageListener.CancellationRequest(flow, saga, new ReplacementId(id)));
    }
}
