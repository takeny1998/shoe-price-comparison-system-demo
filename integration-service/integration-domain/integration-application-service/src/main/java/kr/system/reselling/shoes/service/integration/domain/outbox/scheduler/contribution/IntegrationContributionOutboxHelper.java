package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution;

import org.jspecify.annotations.NonNull;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationContributionOutboxRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;

@Component
@RequiredArgsConstructor
public class IntegrationContributionOutboxHelper {

    private final IntegrationContributionOutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    @Transactional
    public void saveContributionOutboxMessage(final @NonNull IntegrationContributionEventPayload payload,
                                              final @NonNull IntegrationStatus integrationStatus,
                                              final @NonNull SagaStatus sagaStatus,
                                              final @NonNull OutboxStatus outboxStatus,
                                              final @NonNull UUID sagaId) {

        save(IntegrationContributionOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .createdAt(payload.createdAt())
                .type(INTEGRATION_SAGA_NAME)
                .payload(createPayload(payload))
                .sagaStatus(sagaStatus)
                .integrationStatus(integrationStatus)
                .outboxStatus(outboxStatus)
                .build()
        );
    }

    @Transactional
    public @NonNull IntegrationContributionOutboxMessage save(final @NonNull IntegrationContributionOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull IntegrationContributionOutboxMessage message, final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        save(message);
    }

    @Transactional(readOnly = true)
    public Optional<IntegrationContributionOutboxMessage> getBySagaIdAndSagaStatus(
            final @NonNull UUID sagaId, final SagaStatus @NonNull ... statuses
    ) {
        return outboxRepository.findBySagaIdAndSagaStatus(sagaId, statuses);
    }

    @Transactional(readOnly = true)
    public Optional<List<IntegrationContributionOutboxMessage>> getByOutboxStatusAndSagaStatus(
            final @NonNull OutboxStatus outboxStatus, final SagaStatus @NonNull ... statuses
    ) {
        return outboxRepository.findByOutboxStatusAndSagaStatus(outboxStatus, statuses);
    }

    @Transactional
    public void deleteByOutboxStatusAndSagaStatus(final @NonNull OutboxStatus outboxStatus, final SagaStatus @NonNull ... statuses) {
        outboxRepository.deleteByOutboxStatusAndSagaStatus(outboxStatus, statuses);
    }

    private @NonNull String createPayload(final @NonNull IntegrationContributionEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new IntegrationDomainException("IntegrationContributionEventPayload 직렬화에 실패했습니다.", e);
        }
    }
}
