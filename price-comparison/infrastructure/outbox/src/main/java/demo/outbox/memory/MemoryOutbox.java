package demo.outbox.memory;

import demo.outbox.OutboxStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MemoryOutbox<M extends MemoryOutbox.Entry<M>> {
    public interface Entry<E> {
        OutboxStatus outboxStatus();

        E withOutboxStatus(OutboxStatus status);
    }

    private final Map<UUID, M> messages;

    public MemoryOutbox() {
        this(new LinkedHashMap<>());
    }

    private MemoryOutbox(final Map<UUID, M> messages) {
        this.messages = messages;
    }

    public MemoryOutbox<M> copy() {
        return new MemoryOutbox<>(new LinkedHashMap<>(messages));
    }

    public void save(final UUID id, final M message) {
        messages.put(id, message);
    }

    public void queue(final UUID id, final M message) {
        if (!hasStatus(id, OutboxStatus.STARTED)) {
            save(id, message.withOutboxStatus(OutboxStatus.STARTED));
        }
    }

    public List<M> findAll() {
        return List.copyOf(messages.values());
    }

    public List<M> findByStatus(final OutboxStatus status) {
        return messages.values().stream().filter(message -> message.outboxStatus() == status).toList();
    }

    public boolean hasStatus(final UUID id, final OutboxStatus status) {
        final M message = messages.get(id);
        if (message == null) {
            return false;
        }
        return message.outboxStatus() == status;
    }

    public void updateStatus(final UUID id, final OutboxStatus status) {
        final M message = messages.get(id);
        if (message == null) {
            return;
        }
        if (message.outboxStatus() == OutboxStatus.STARTED) {
            messages.put(id, message.withOutboxStatus(status));
        }
    }
}
