package demo.market.domain.event;

import demo.market.domain.entity.Update;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

public final class UpdateAlreadyConfirmedEvent extends UpdateEvent {
    @Builder
    public UpdateAlreadyConfirmedEvent(final Update update, final Instant createdAt) {
        super(update, createdAt, List.of());
    }
}
