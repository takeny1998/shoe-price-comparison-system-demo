package demo.market.domain.event;

import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

@Getter
@Accessors(fluent = true)
public final class UpdateFailedEvent extends UpdateEvent {
    private final @Nullable UpdateId updateId;

    @Builder
    public UpdateFailedEvent(final Update update, final @Nullable UpdateId updateId, final List<String> failureMessages,
                             final Instant createdAt) {
        super(update, createdAt, failureMessages);
        this.updateId = updateId;
    }
}
