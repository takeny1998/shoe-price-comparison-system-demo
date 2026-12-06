package demo.opportunity.application.outbox.scheduler;

import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.opportunity.application.ports.output.message.publisher.ProfitNotificationMessagePublisher;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxScheduler implements OutboxScheduler {
    private final IntegrationOutboxHelper contributions;
    private final ContributionResponseMessagePublisher responsePublisher;
    private final NotificationOutboxHelper releases;
    private final ProfitNotificationMessagePublisher messagePublisher;

    @Override
    public void processOutboxMessage() {
        for (final demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse response : contributions.findByOutboxStatus(OutboxStatus.STARTED)) {
            responsePublisher.publish(response, contributions::updateOutboxMessage);
        }
        for (final NotificationOutboxMessage message : releases.findByOutboxStatus(OutboxStatus.STARTED)) {
            messagePublisher.publish(message, releases::updateOutboxMessage);
        }
    }
}
