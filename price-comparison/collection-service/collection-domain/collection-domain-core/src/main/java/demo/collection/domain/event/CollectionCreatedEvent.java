package demo.collection.domain.event;

import demo.collection.domain.entity.Collection;
import java.time.Instant;
import lombok.Builder;

public final class CollectionCreatedEvent extends CollectionEvent {
    @Builder
    public CollectionCreatedEvent(final Collection collection, final Instant createdAt) {
        super(collection, createdAt);
    }
}
