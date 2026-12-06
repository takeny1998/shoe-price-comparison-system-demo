package demo.integration.application.outbox.scheduler;

import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.output.message.publisher.ContributionCancellationRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.IntegrationContributionRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProfitReleaseRequestMessagePublisher;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Approval;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Contribution;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Release;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxScheduler implements OutboxScheduler {
    private final IntegrationOutboxDispatchRepository outbox;
    private final IntegrationContributionRequestMessagePublisher contributions;
    private final ProductApprovalRequestMessagePublisher approvals;
    private final ContributionCancellationRequestMessagePublisher cancellations;
    private final ProfitReleaseRequestMessagePublisher releases;

    private final IntegrationContributionOutboxHelper contributionOutbox;
    private final ObservationOutboxHelper observationOutbox;

    @Override
    public void processOutboxMessage() {
        for (final Transmission<?> message : outbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            switch (message.payload()) {
                case Contribution payload -> contributions.publish(message.withPayload(payload), contributionOutbox::updateOutboxMessage);
                case Approval payload -> approvals.publish(message.withPayload(payload), observationOutbox::updateOutboxMessage);
                case Cancellation payload -> cancellations.publish(message.withPayload(payload), contributionOutbox::updateOutboxMessage);
                case Release payload -> releases.publish(message.withPayload(payload), observationOutbox::updateOutboxMessage);
            }
        }
    }
}
