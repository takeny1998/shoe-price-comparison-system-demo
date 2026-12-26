package demo.opportunity.application.outbox.scheduler.replacement;

import demo.opportunity.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementOutboxScheduler implements OutboxScheduler {
    private final ReplacementOutboxHelper outboxHelper;
    private final ContributionResponseMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final ReplacementOutboxMessage response : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(response, outboxHelper::updateOutboxMessage);
        }
    }
}
