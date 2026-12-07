package demo.member.application.outbox.scheduler.opportunity;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxScheduler implements OutboxScheduler {
    private final OpportunityOutboxHelper outboxHelper;
    private final OpportunityResponseMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final OpportunityOutboxMessage receipt : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(receipt, outboxHelper::updateOutboxMessage);
        }
    }
}
