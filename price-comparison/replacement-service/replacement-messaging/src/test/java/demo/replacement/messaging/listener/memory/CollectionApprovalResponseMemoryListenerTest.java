package demo.replacement.messaging.listener.memory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.CollectionMessages.ApprovalResponse;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

class CollectionApprovalResponseMemoryListenerTest {
    @Test
    void distinguishesApprovalAndRefusalFromCancellationResponses() {
        ReplacementMessageListener port = mock(ReplacementMessageListener.class);
        CollectionApprovalResponseMemoryListener listener =
                new CollectionApprovalResponseMemoryListener(
                        port, new ReplacementMessagingDataMapper());
        UUID saga = UUID.randomUUID();
        UUID flow = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        for (ApprovalResponse invalid :
                List.of(
                        CollectionMessages.ApprovalResponse.builder()
                                .replacementId(id)
                                .status("APPROVED")
                                .cancellation(true)
                                .failures(List.of())
                                .build(),
                        CollectionMessages.ApprovalResponse.builder()
                                .replacementId(id)
                                .status("CANCELLED")
                                .cancellation(false)
                                .failures(List.of())
                                .build(),
                        CollectionMessages.ApprovalResponse.builder()
                                .replacementId(id)
                                .status("UNKNOWN")
                                .cancellation(false)
                                .failures(List.of())
                                .build())) {
            assertThrows(ReplacementMessagingException.class, () ->
                    listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, invalid)));
        }
        verifyNoInteractions(port);

        ApprovalResponse approved =
                CollectionMessages.ApprovalResponse.builder()
                        .replacementId(id)
                        .status("APPROVED")
                        .cancellation(false)
                        .failures(List.of())
                        .build();
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, approved));
        verify(port)
                .onApprovalResponse(
                        ReplacementMessageListener.ApprovalResponse.builder()
                                .sagaId(saga)
                                .replacementId(new ReplacementId(id))
                                .approved(true)
                                .failures(List.of())
                                .build());

        ApprovalResponse refused =
                CollectionMessages.ApprovalResponse.builder()
                        .replacementId(id)
                        .status("FAILED")
                        .cancellation(false)
                        .failures(List.of("이미 변경됨"))
                        .build();
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, refused));
        verify(port)
                .onApprovalResponse(
                        ReplacementMessageListener.ApprovalResponse.builder()
                                .sagaId(saga)
                                .replacementId(new ReplacementId(id))
                                .approved(false)
                                .failures(List.of("이미 변경됨"))
                                .build());
        verifyNoMoreInteractions(port);
    }
}
