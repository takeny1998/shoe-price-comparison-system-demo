package demo.replacement.messaging.listener.memory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MarketMessages.UpdateResponse;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

class UpdateResponseMemoryListenerTest {
    @Test
    void rejectsUnknownStatusAndDispatchesFailureWithNoUpdateId() {
        ReplacementMessageListener port = mock(ReplacementMessageListener.class);
        UpdateResponseMemoryListener listener =
                new UpdateResponseMemoryListener(port, new ReplacementMessagingDataMapper());
        UUID saga = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        UpdateResponse bad =
                MarketMessages.UpdateResponse.builder()
                        .replacementId(id)
                        .updateId(null)
                        .status("UNKNOWN")
                        .failures(List.of())
                        .build();
        assertThrows(ReplacementMessagingException.class, () ->
                listener.receive(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, bad)));
        UpdateResponse failed =
                MarketMessages.UpdateResponse.builder()
                        .replacementId(id)
                        .updateId(null)
                        .status("FAILED")
                        .failures(List.of("거절"))
                        .build();
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), saga, failed));
        verify(port)
                .onUpdateResponse(
                        ReplacementMessageListener.UpdateResponse.builder()
                                .sagaId(saga)
                                .replacementId(new ReplacementId(id))
                                .updateId(null)
                                .status(UpdateStatus.FAILED)
                                .failures(List.of("거절"))
                                .build());
        verifyNoMoreInteractions(port);
    }
}
