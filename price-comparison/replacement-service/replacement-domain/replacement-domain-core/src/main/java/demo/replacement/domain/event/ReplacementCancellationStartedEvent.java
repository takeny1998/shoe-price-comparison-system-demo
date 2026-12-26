package demo.replacement.domain.event;

import demo.replacement.domain.entity.Replacement;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

public final class ReplacementCancellationStartedEvent extends ReplacementEvent {
    @Builder
    public ReplacementCancellationStartedEvent(final Replacement replacement, final Instant createdAt, final List<String> failureMessages) {
        super(replacement, createdAt, failureMessages);
    }
}
