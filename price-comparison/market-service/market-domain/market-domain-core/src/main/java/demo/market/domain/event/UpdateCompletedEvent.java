package demo.market.domain.event;

import demo.market.domain.entity.Item;
import demo.market.domain.entity.Update;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class UpdateCompletedEvent extends UpdateEvent {
    private final List<Item> changedItems;

    @Builder
    public UpdateCompletedEvent(final Update update, final List<Item> changedItems, final Instant createdAt) {
        super(update, createdAt, List.of());
        this.changedItems = List.copyOf(changedItems);
    }
}
