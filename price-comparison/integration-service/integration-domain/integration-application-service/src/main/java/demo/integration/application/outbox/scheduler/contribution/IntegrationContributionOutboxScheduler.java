package demo.integration.application.outbox.scheduler.contribution;

import demo.integration.application.ports.output.message.publisher.IntegrationContributionRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxScheduler implements OutboxScheduler {
    private final IntegrationContributionOutboxHelper outbox;
    private final IntegrationContributionRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        outbox.findReadyRequests().forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
    }
}
