package demo.collection.messaging.listener.memory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.messaging.exception.CollectionMessagingException;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MessageEnvelope;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class CollectionApprovalRequestMemoryListenerTest {
    @Test
    void routesCancellationWithOriginalCorrelationAndRejectsMissingSaga() {
        CollectionMessageListener port = mock(CollectionMessageListener.class);
        CollectionApprovalRequestMemoryListener listener =
                new CollectionApprovalRequestMemoryListener(
                        port, new CollectionMessagingDataMapper());
        ApprovalRequest body =
                CollectionMessages.ApprovalRequest.builder()
                        .replacementId(UUID.randomUUID())
                        .collectionId(UUID.randomUUID())
                        .revision(7)
                        .cancellation(true)
                        .build();
        UUID flow = UUID.randomUUID();
        assertThrows(CollectionMessagingException.class,
                () -> listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, null, body)));
        verifyNoInteractions(port);
        UUID saga = UUID.randomUUID();
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, body));
        verify(port)
                .cancelReplacement(
                        CollectionMessageListener.ApprovalRequest.builder()
                                .flowId(flow)
                                .sagaId(saga)
                                .replacementId(new ReplacementId(body.replacementId()))
                                .collectionId(new CollectionId(body.collectionId()))
                                .revision(7)
                                .build());
        verifyNoMoreInteractions(port);
    }
}
