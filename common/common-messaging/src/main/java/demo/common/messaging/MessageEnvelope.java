package demo.common.messaging;

import org.jspecify.annotations.Nullable;
import java.util.Objects;
import java.util.UUID;

public record MessageEnvelope<T>(UUID messageId, UUID flowId, @Nullable UUID sagaId, T payload) {
    public MessageEnvelope {
        Objects.requireNonNull(messageId);
        Objects.requireNonNull(flowId);
        Objects.requireNonNull(payload);
    }
}
