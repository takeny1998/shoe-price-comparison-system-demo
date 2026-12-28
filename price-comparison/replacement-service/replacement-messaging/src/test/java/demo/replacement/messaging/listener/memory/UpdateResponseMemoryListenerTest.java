package demo.replacement.messaging.listener.memory;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpdateResponseMemoryListenerTest {
    @Test
    void rejectsUnknownStatusAndDispatchesFailureWithNoUpdateId() {
        var port = mock(ReplacementMessageListener.class);
        var listener = new UpdateResponseMemoryListener(port, new ReplacementMessagingDataMapper());
        var saga = UUID.randomUUID();
        var id = UUID.randomUUID();
        var bad = new MarketMessages.UpdateResponse(id, null, "UNKNOWN", List.of());
        assertThrows(ReplacementMessagingException.class, () ->
                listener.receive(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, bad)));
        var failed = new MarketMessages.UpdateResponse(id, null, "FAILED", List.of("거절"));
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, failed));
        verify(port).onUpdateResponse(new ReplacementMessageListener.UpdateResponse(
                saga, new ReplacementId(id), null, UpdateStatus.FAILED, List.of("거절")));
        verifyNoMoreInteractions(port);
    }
}
