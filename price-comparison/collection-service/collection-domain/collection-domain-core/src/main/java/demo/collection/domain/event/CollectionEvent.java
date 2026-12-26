package demo.collection.domain.event;

import demo.collection.domain.entity.Collection;
import demo.common.domain.event.DomainEvent;
import java.time.Instant;

public abstract class CollectionEvent extends DomainEvent<Collection> {
    protected CollectionEvent(final Collection collection, final Instant createdAt) {
        super(collection, createdAt);
    }

    public Collection collection() {
        return aggregateRoot();
    }
}
