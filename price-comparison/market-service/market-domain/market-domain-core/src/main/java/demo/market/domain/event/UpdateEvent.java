package demo.market.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Update;
import java.time.Instant;
import java.util.List;

public abstract class UpdateEvent extends DomainEvent<Update> {
    protected UpdateEvent(final Update update, final Instant createdAt, final List<String> failures) {
        super(update, createdAt, failures);
    }

    public Update update() {
        return aggregateRoot();
    }

    public List<Item> changedItems() {
        return List.of();
    }
}
