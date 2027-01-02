package demo.replacement.domain.event;

import demo.replacement.domain.entity.Replacement;
import java.time.Instant;
import lombok.Builder;

public final class ReplacementCancellationStartedEvent extends ReplacementEvent {
    @Builder
    public ReplacementCancellationStartedEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }
}
