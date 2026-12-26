package demo.replacement.domain.event;

import demo.replacement.domain.entity.Replacement;
import java.time.Instant;
import lombok.Builder;

public final class ReplacementUpdatedEvent extends ReplacementEvent {
    @Builder
    public ReplacementUpdatedEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }
}
