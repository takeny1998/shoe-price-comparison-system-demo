package demo.common.messaging;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MemoryOutbox {
    private final Map<UUID, MessageEnvelope<?>> pending = new LinkedHashMap<>();

    public void append(final MessageEnvelope<?> message) {
        pending.putIfAbsent(message.messageId(), message);
    }

    public List<MessageEnvelope<?>> pending() {
        return List.copyOf(pending.values());
    }

    public void markPublished(final UUID messageId) {
        pending.remove(messageId);
    }
}
