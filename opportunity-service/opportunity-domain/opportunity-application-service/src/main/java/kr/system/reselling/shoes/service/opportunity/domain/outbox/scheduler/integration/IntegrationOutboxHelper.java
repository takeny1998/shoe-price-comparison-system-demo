package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.integration;

import org.jspecify.annotations.NonNull;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.service.opportunity.domain.exception.OpportunityApplicationException;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.IntegrationOutboxRepository;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;

@Component
@RequiredArgsConstructor
public class IntegrationOutboxHelper {

    private final IntegrationOutboxRepository repository;

    private final ObjectMapper objectMapper;

    private final Clock clock;

    @Transactional
    public void saveResponseOutboxMessage(final @NonNull IntegrationEventPayload payload,
                                          final @NonNull ContributionStatus contributionStatus,
                                          final @NonNull OutboxStatus outboxStatus,
                                          final @NonNull UUID sagaId) {
        save(IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .createdAt(payload.createdAt())
                .processedAt(clock.instant())
                .type(INTEGRATION_SAGA_NAME)
                .payload(createPayload(payload))
                .contributionStatus(contributionStatus)
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional(readOnly = true)
    public Optional<IntegrationOutboxMessage> getCompletedBySagaIdAndContributionStatuses(
            final @NonNull UUID sagaId, final ContributionStatus @NonNull ... contributionStatuses) {
        return repository.findBySagaIdAndContributionStatusInAndOutboxStatus(
                sagaId, List.of(contributionStatuses), OutboxStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public Optional<List<IntegrationOutboxMessage>> getByOutboxStatus(final @NonNull OutboxStatus status) {
        return repository.findByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull IntegrationOutboxMessage message, final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        save(message);
    }

    @Transactional
    public void deleteByOutboxStatus(final @NonNull OutboxStatus status) {
        repository.deleteByOutboxStatus(status);
    }

    private void save(final @NonNull IntegrationOutboxMessage message) {
        repository.save(message);
    }

    private String createPayload(final @NonNull IntegrationEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new OpportunityApplicationException("ContributionResponseEventPayload 직렬화에 실패했습니다.", e);
        }
    }
}
