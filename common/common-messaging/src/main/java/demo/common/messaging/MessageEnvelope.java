package demo.common.messaging;

import java.util.Objects;
import java.util.UUID;

public record MessageEnvelope<T>(UUID messageId, UUID flowId, UUID sagaId, T payload) {
    public MessageEnvelope {
        Objects.requireNonNull(messageId);
        Objects.requireNonNull(flowId);
        Objects.requireNonNull(payload);
    }
}
