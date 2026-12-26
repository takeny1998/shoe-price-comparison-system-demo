package demo.replacement.domain;

import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementEvent;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.event.ReplacementFailedEvent;
import demo.replacement.domain.event.ReplacementUpdatedEvent;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.replacement.domain.event.ReplacementCancelledEvent;
import demo.replacement.domain.valueobject.ReplacementStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementDomainServiceImpl implements ReplacementDomainService {
    private final Clock clock;

    @Override
    public ReplacementEvent createReplacement(final Replacement replacement) {
        final Instant createdAt = clock.instant();
        final List<String> failures = replacement.validate();
        if (!failures.isEmpty()) {
            return ReplacementFailedEvent.builder().replacement(replacement).createdAt(createdAt).failureMessages(failures).build();
        }
        replacement.initialize(createdAt);
        return ReplacementCreatedEvent.builder().replacement(replacement).createdAt(createdAt).build();
    }

    @Override
    public ReplacementUpdatedEvent updateReplacement(final Replacement replacement) {
        replacement.updateStatus(ReplacementStatus.UPDATED);
        return ReplacementUpdatedEvent.builder().replacement(replacement).createdAt(clock.instant()).build();
    }

    @Override
    public ReplacementApprovedEvent approveReplacement(final Replacement replacement) {
        replacement.updateStatus(ReplacementStatus.APPROVED);
        return ReplacementApprovedEvent.builder().replacement(replacement).createdAt(clock.instant()).build();
    }

    @Override
    public ReplacementCancellationStartedEvent startReplacementCancellation(final Replacement replacement, final List<String> failures) {
        replacement.updateStatus(ReplacementStatus.CANCELLING);
        replacement.updateFailures(failures);
        return ReplacementCancellationStartedEvent.builder().replacement(replacement).createdAt(clock.instant())
                .failureMessages(failures).build();
    }

    @Override
    public ReplacementCancelledEvent cancelReplacement(final Replacement replacement, final List<String> failures) {
        replacement.updateStatus(ReplacementStatus.CANCELLED);
        replacement.updateFailures(failures);
        return ReplacementCancelledEvent.builder().replacement(replacement).createdAt(clock.instant())
                .failureMessages(failures).build();
    }
}
