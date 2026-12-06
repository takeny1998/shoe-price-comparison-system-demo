package demo.opportunity.application.outbox.scheduler;

import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.opportunity.application.ports.output.message.publisher.ProfitNotificationMessagePublisher;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxScheduler {
    private final IntegrationOutboxRepository contributions;
    private final ContributionResponseMessagePublisher responsePublisher;
    private final NotificationOutboxRepository releases;
    private final ProfitNotificationMessagePublisher messagePublisher;

    public void publishPending() {
        for (final demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse response : contributions.pendingResponses()) {
            responsePublisher.publish(response);
            contributions.markResponsePublished(response);
        }
        for (final NotificationOutboxMessage message : releases.pendingNotices()) {
            messagePublisher.publish(message);
            releases.markNoticePublished(message.messageId());
        }
    }
}
