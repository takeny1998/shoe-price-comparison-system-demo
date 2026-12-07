package demo.outbox.memory;

import demo.outbox.OutboxStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MemoryOutbox<M> {
    private final Map<UUID, Publication<M>> publications;

    public MemoryOutbox() {
        this(new LinkedHashMap<>());
    }

    private MemoryOutbox(final Map<UUID, Publication<M>> publications) {
        this.publications = publications;
    }

    public MemoryOutbox<M> copy() {
        return new MemoryOutbox<>(new LinkedHashMap<>(publications));
    }

    public void save(final UUID id, final M message) {
        publications.put(id, new Publication<>(message, OutboxStatus.STARTED));
    }

    public void queue(final UUID id, final M message) {
        if (!hasStatus(id, OutboxStatus.STARTED)) {
            publications.remove(id);
            save(id, message);
        }
    }

    public List<M> findAll() {
        return publications.values().stream().map(Publication::message).toList();
    }

    public void replaceMessage(final UUID id, final M message) {
        publications.computeIfPresent(id, (key, publication) -> new Publication<>(message, publication.status()));
    }

    public List<M> findByStatus(final OutboxStatus status) {
        return publications.values().stream()
                .filter(publication -> publication.status() == status)
                .map(Publication::message)
                .toList();
    }

    public boolean hasStatus(final UUID id, final OutboxStatus status) {
        final Publication<M> publication = publications.get(id);
        return publication != null && publication.status() == status;
    }

    public void updateStatus(final UUID id, final OutboxStatus status) {
        final Publication<M> publication = publications.get(id);
        if (publication != null && publication.status() == OutboxStatus.STARTED) {
            publications.put(id, new Publication<>(publication.message(), status));
        }
    }

    private record Publication<M>(M message, OutboxStatus status) {}
}
