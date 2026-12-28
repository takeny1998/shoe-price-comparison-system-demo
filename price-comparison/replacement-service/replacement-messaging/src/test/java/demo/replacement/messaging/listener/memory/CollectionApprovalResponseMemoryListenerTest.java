package demo.replacement.messaging.listener.memory;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionApprovalResponseMemoryListenerTest {
    @Test
    void distinguishesApprovalAndRefusalFromCancellationResponses() {
        var port = mock(ReplacementMessageListener.class);
        var listener = new CollectionApprovalResponseMemoryListener(port, new ReplacementMessagingDataMapper());
        var saga = UUID.randomUUID();
        var flow = UUID.randomUUID();
        var id = UUID.randomUUID();
        for (var invalid : List.of(
                new CollectionMessages.ApprovalResponse(id, "APPROVED", true, List.of()),
                new CollectionMessages.ApprovalResponse(id, "CANCELLED", false, List.of()),
                new CollectionMessages.ApprovalResponse(id, "UNKNOWN", false, List.of()))) {
            assertThrows(ReplacementMessagingException.class, () ->
                    listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, invalid)));
        }
        verifyNoInteractions(port);

        var approved = new CollectionMessages.ApprovalResponse(id, "APPROVED", false, List.of());
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, approved));
        verify(port).onApprovalResponse(new ReplacementMessageListener.ApprovalResponse(
                saga, new ReplacementId(id), true, List.of()));

        var refused = new CollectionMessages.ApprovalResponse(id, "FAILED", false, List.of("이미 변경됨"));
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, refused));
        verify(port).onApprovalResponse(new ReplacementMessageListener.ApprovalResponse(
                saga, new ReplacementId(id), false, List.of("이미 변경됨")));
        verifyNoMoreInteractions(port);
    }
}
