package demo.replacement.domain.event;

import lombok.Builder;
import demo.replacement.domain.entity.Replacement;
import java.time.Instant;

public final class ReplacementCreatedEvent extends ReplacementEvent {
    @Builder
    public ReplacementCreatedEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }
}
