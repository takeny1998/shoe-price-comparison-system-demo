package demo.collection.messaging.listener.memory;

import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.messaging.exception.CollectionMessagingException;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionApprovalRequestMemoryListenerTest {
    @Test
    void routesCancellationWithOriginalCorrelationAndRejectsMissingSaga() {
        var port = mock(CollectionMessageListener.class);
        var listener = new CollectionApprovalRequestMemoryListener(port, new CollectionMessagingDataMapper());
        var body = new CollectionMessages.ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(), 7, true);
        var flow = UUID.randomUUID();
        assertThrows(CollectionMessagingException.class,
                () -> listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, null, body)));
        verifyNoInteractions(port);
        var saga = UUID.randomUUID();
        listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, body));
        verify(port).cancelReplacement(new CollectionMessageListener.ApprovalRequest(flow, saga,
                new ReplacementId(body.replacementId()), new CollectionId(body.collectionId()), 7));
        verifyNoMoreInteractions(port);
    }
}
