package demo.replacement.domain;

import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.replacement.domain.event.ReplacementCancelledEvent;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.event.ReplacementUpdatedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public final class ReplacementDomainServiceImpl implements ReplacementDomainService {
    private final Clock clock;

    @Override
    public ReplacementCreatedEvent createReplacement(final Replacement replacement) {
        final List<String> failures = replacement.validate();
        if (!failures.isEmpty()) {
            throw new ReplacementDomainException(String.join(", ", failures));
        }

        final Instant createdAt = clock.instant();
        replacement.initialize(createdAt);

        return ReplacementCreatedEvent.builder().replacement(replacement).createdAt(createdAt).build();
    }

    @Override
    public ReplacementUpdatedEvent recordPriceApplied(final Replacement replacement) {
        replacement.validateTransitionTo(ReplacementStatus.UPDATED);

        replacement.updateStatus(ReplacementStatus.UPDATED);

        return ReplacementUpdatedEvent.builder().replacement(replacement).createdAt(clock.instant()).build();
    }

    @Override
    public ReplacementApprovedEvent approveReplacement(final Replacement replacement) {
        replacement.validateTransitionTo(ReplacementStatus.APPROVED);

        replacement.updateStatus(ReplacementStatus.APPROVED);

        return ReplacementApprovedEvent.builder().replacement(replacement).createdAt(clock.instant()).build();
    }

    @Override
    public ReplacementCancellationStartedEvent startReplacementCancellation(
            final Replacement replacement, final List<String> failures) {
        replacement.validateTransitionTo(ReplacementStatus.CANCELLING);

        replacement.updateStatus(ReplacementStatus.CANCELLING);
        replacement.updateFailures(failures);

        return ReplacementCancellationStartedEvent.builder()
                .replacement(replacement)
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public ReplacementCancelledEvent cancelReplacement(final Replacement replacement, final List<String> failures) {
        replacement.validateTransitionTo(ReplacementStatus.CANCELLED);

        replacement.updateStatus(ReplacementStatus.CANCELLED);
        replacement.updateFailures(failures);

        return ReplacementCancelledEvent.builder().replacement(replacement).createdAt(clock.instant()).build();
    }
}
