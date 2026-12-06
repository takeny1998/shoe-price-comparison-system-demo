package demo.integration.application.outbox.scheduler.contribution;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxHelper {
    private final IntegrationOutboxDispatchRepository repository;

    public void updateOutboxMessage(final Transmission<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
