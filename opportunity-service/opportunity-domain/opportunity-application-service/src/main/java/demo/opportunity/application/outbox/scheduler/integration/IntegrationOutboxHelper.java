package demo.opportunity.application.outbox.scheduler.integration;

import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class IntegrationOutboxHelper {
    private final IntegrationOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<IntegrationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findResponsesByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final IntegrationOutboxMessage message, final OutboxStatus status) {
        repository.updateResponseStatus(message, status);
    }

    @Transactional
    public void saveResponseOutboxMessage(final UUID flowId, final UUID sagaId, final ContributionEventPayload payload) {
        repository.saveResponse(new IntegrationOutboxMessage(UUID.randomUUID(), flowId, sagaId, IntegrationOutboxMessage.INTEGRATION_SAGA_NAME, payload));
    }

    @Transactional
    public boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final List<ContributionStatus> statuses = cancellation
                ? List.of(ContributionStatus.CANCELLED)
                : List.of(ContributionStatus.COMPLETED, ContributionStatus.FAILED);
        final Optional<IntegrationOutboxMessage> response = repository.findResponse(sagaId, statuses);
        response.ifPresent(repository::queueResponse);
        return response.isPresent();
    }
}
