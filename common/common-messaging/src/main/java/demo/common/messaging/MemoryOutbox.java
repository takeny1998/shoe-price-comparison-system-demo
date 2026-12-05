package demo.common.messaging;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MemoryOutbox {
    private final Map<UUID, MemoryOutboxMessage> messages = new LinkedHashMap<>();

    public void append(final MessageEnvelope<?> message) {
        messages.put(message.messageId(), new MemoryOutboxMessage(message, OutboxStatus.STARTED));
    }

    public List<MessageEnvelope<?>> pending() {
        return messages.values().stream().filter(item -> item.status() == OutboxStatus.STARTED)
                .map(MemoryOutboxMessage::message).toList();
    }

    public void markPublished(final UUID messageId) {
        messages.computeIfPresent(messageId, (id, item) ->
                new MemoryOutboxMessage(item.message(), OutboxStatus.COMPLETED));
    }
}
