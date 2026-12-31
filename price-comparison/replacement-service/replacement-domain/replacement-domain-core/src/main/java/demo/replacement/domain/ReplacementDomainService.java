package demo.replacement.domain;

import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.replacement.domain.event.ReplacementCancelledEvent;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.event.ReplacementUpdatedEvent;

import java.util.List;

public interface ReplacementDomainService {
    ReplacementCreatedEvent createReplacement(Replacement replacement);

    ReplacementUpdatedEvent recordPriceApplied(Replacement replacement);

    ReplacementApprovedEvent approveReplacement(Replacement replacement);

    ReplacementCancellationStartedEvent startReplacementCancellation(Replacement replacement, List<String> failures);

    ReplacementCancelledEvent cancelReplacement(Replacement replacement, List<String> failures);
}
