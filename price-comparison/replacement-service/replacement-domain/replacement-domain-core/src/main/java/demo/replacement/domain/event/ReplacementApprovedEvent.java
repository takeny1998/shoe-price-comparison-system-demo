package demo.replacement.domain.event;

import lombok.Builder;
import demo.replacement.domain.entity.Replacement;
import java.time.Instant;

public final class ReplacementApprovedEvent extends ReplacementEvent {
    @Builder
    public ReplacementApprovedEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }
}
