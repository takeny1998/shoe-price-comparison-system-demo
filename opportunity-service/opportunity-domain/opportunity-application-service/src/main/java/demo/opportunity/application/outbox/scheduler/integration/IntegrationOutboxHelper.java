package demo.opportunity.application.outbox.scheduler.integration;

import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxHelper {
    private final IntegrationOutboxRepository repository;

    public List<ContributionResponse> findByOutboxStatus(final OutboxStatus status) {
        return repository.findResponsesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final ContributionResponse message, final OutboxStatus status) {
        repository.updateResponseStatus(message, status);
    }
}
