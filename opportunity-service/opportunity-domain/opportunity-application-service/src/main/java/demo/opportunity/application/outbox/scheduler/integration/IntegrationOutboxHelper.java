package demo.opportunity.application.outbox.scheduler.integration;

import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxHelper {
    private final IntegrationOutboxRepository repository;

    public List<IntegrationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findResponsesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final IntegrationOutboxMessage message, final OutboxStatus status) {
        repository.updateResponseStatus(message, status);
    }

    public void saveResponseOutboxMessage(final UUID flowId, final UUID sagaId, final ContributionEventPayload payload) {
        repository.saveResponse(new IntegrationOutboxMessage(UUID.randomUUID(), flowId, sagaId, IntegrationOutboxMessage.INTEGRATION_SAGA_NAME, payload));
    }

    public boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<IntegrationOutboxMessage> response = repository.findResponse(sagaId, cancellation);
        response.ifPresent(repository::queueResponse);
        return response.isPresent();
    }
}
