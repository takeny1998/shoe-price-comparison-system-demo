package demo.replacement.domain.event;

import demo.replacement.domain.entity.Replacement;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

public final class ReplacementCancelledEvent extends ReplacementEvent {
    @Builder
    public ReplacementCancelledEvent(final Replacement replacement, final Instant createdAt, final List<String> failureMessages) {
        super(replacement, createdAt, failureMessages);
    }
}
