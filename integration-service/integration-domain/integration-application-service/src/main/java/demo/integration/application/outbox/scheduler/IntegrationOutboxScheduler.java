package demo.integration.application.outbox.scheduler;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Contribution;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.output.message.publisher.ContributionCancellationRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.IntegrationContributionRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import demo.integration.application.ports.output.message.publisher.ProfitReleaseRequestMessagePublisher;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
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
        for (final IntegrationRequestOutboxMessage<?> message : outbox.findByOutboxStatus(OutboxStatus.STARTED)) {
            switch (message.payload()) {
                case Contribution payload -> {
                    if (contributionOutbox.canPublish(message.sagaId(), SagaStatus.STARTED)) {
                        contributions.publish(message.withPayload(payload), contributionOutbox::updateOutboxMessage);
                    }
                }
                case Approval payload -> {
                    if (observationOutbox.canPublishApproval(message.sagaId())) {
                        approvals.publish(message.withPayload(payload), observationOutbox::updateOutboxMessage);
                    }
                }
                case Cancellation payload -> {
                    if (contributionOutbox.canPublish(message.sagaId(), SagaStatus.COMPENSATING)) {
                        cancellations.publish(message.withPayload(payload), contributionOutbox::updateOutboxMessage);
                    }
                }
                case Release payload -> releases.publish(message.withPayload(payload), observationOutbox::updateOutboxMessage);
            }
        }
    }
}
