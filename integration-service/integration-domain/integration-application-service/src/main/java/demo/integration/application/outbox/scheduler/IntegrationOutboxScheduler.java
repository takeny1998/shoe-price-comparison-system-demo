package demo.integration.application.outbox.scheduler;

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
public final class IntegrationOutboxScheduler {
    private final IntegrationOutboxDispatchRepository outbox;
    private final IntegrationContributionRequestMessagePublisher contributions;
    private final ProductApprovalRequestMessagePublisher approvals;
    private final ContributionCancellationRequestMessagePublisher cancellations;
    private final ProfitReleaseRequestMessagePublisher releases;

    public void publishPending() {
        for (final Transmission message : outbox.pending()) {
            switch (message.payload()) {
                case Contribution payload -> contributions.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
                case Approval payload -> approvals.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
                case Cancellation payload -> cancellations.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
                case Release payload -> releases.publish(message.messageId(), message.flowId(), message.sagaId(), payload);
            }
            outbox.markPublished(message.messageId());
        }
    }
}
