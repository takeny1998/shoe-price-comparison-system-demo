package demo.common.messaging;

import org.jspecify.annotations.Nullable;
import java.util.UUID;

public record MessageEnvelope<T>(UUID messageId, UUID flowId, @Nullable UUID sagaId, T payload) {}
