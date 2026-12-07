package demo.opportunity.application.outbox.scheduler.integration;

import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxScheduler implements OutboxScheduler {
    private final IntegrationOutboxHelper outboxHelper;
    private final ContributionResponseMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final IntegrationOutboxMessage response : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(response, outboxHelper::updateOutboxMessage);
        }
    }
}
