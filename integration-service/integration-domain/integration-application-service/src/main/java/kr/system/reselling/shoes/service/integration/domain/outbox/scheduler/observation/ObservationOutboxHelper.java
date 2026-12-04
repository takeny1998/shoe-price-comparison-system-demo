package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationEventPayload;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.IntegrationApprovalEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ProfitReleaseEventPayload;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.ObservationOutboxRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.observation.FlowConstants.OBSERVATION_FLOW_NAME;
import static kr.system.reselling.shoes.flow.observation.FlowConstants.PROFIT_RELEASE_FLOW_NAME;
import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;

@Component
@RequiredArgsConstructor
public class ObservationOutboxHelper {

    private final ObservationOutboxRepository observationOutboxRepository;

    private final ObjectMapper objectMapper;

    private final Clock clock;

    @Transactional
    public void saveApprovalOutboxMessage(
            final @NonNull IntegrationApprovalEventPayload payload,
            final @NonNull IntegrationStatus integrationStatus,
            final @NonNull SagaStatus sagaStatus,
            final @NonNull OutboxStatus outboxStatus,
            final @NonNull UUID sagaId
    ) {
        save(ObservationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .createdAt(payload.createdAt())
                .type(INTEGRATION_SAGA_NAME)
                .payload(createPayload(payload))
                .sagaStatus(sagaStatus)
                .integrationStatus(integrationStatus)
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public void saveProfitReleaseMessage(
            final @NonNull UUID sagaId,
            final @NonNull UUID integrationId,
            final @NonNull Instant createdAt) {
        save(ObservationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(sagaId)
                .sagaId(sagaId)
                .type(PROFIT_RELEASE_FLOW_NAME)
                .payload(createPayload(ProfitReleaseEventPayload.builder()
                        .integrationId(integrationId)
                        .createdAt(createdAt)
                        .build()))
                .integrationStatus(IntegrationStatus.APPROVED)
                .sagaStatus(SagaStatus.SUCCEEDED)
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(createdAt)
                .build());
    }

    @Transactional
    public void saveObservationOutboxMessage(
            final @NonNull ObservationEventPayload payload,
            final @NonNull IntegrationStatus integrationStatus,
            final @NonNull OutboxStatus outboxStatus,
            final @NonNull UUID flowId
    ) {
        save(ObservationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(flowId)
                .createdAt(clock.instant())
                .type(OBSERVATION_FLOW_NAME)
                .payload(createPayload(payload))
                .integrationStatus(integrationStatus)
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public @NonNull ObservationOutboxMessage save(final @NonNull ObservationOutboxMessage message) {
        return observationOutboxRepository.save(message);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<ObservationOutboxMessage> getApprovalMessageBySagaIdAndSagaStatus(
            final @NonNull UUID sagaId, final SagaStatus @NonNull ... statuses) {
        return observationOutboxRepository.findByTypeAndSagaIdAndSagaStatusIn(INTEGRATION_SAGA_NAME, sagaId, statuses);
    }

    @Transactional(readOnly = true)
    public Optional<List<ObservationOutboxMessage>> getApprovalMessageByOutboxStatusAndSagaStatusIn(
            final @NonNull OutboxStatus outboxStatus, final SagaStatus @NonNull ... statuses) {
        return observationOutboxRepository.findByTypeAndOutboxStatusAndSagaStatusIn(INTEGRATION_SAGA_NAME, outboxStatus, statuses);
    }

    @Transactional(readOnly = true)
    public Optional<List<ObservationOutboxMessage>> getObservationMessageByOutboxStatus(@NonNull OutboxStatus outboxStatus) {
        return observationOutboxRepository.findByTypeAndOutboxStatus(OBSERVATION_FLOW_NAME, outboxStatus);
    }

    @Transactional(readOnly = true)
    public Optional<List<ObservationOutboxMessage>> getProfitReleaseMessagesByOutboxStatus(
            final @NonNull OutboxStatus outboxStatus) {
        return observationOutboxRepository.findByTypeAndOutboxStatus(PROFIT_RELEASE_FLOW_NAME, outboxStatus);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<ObservationOutboxMessage> getCompletedObservationMessageByFlowIdAndOutboxStatus(final @Nullable UUID flowId, @NonNull OutboxStatus outboxStatus) {
        return observationOutboxRepository.findByTypeAndFlowIdAndOutboxStatus(OBSERVATION_FLOW_NAME, flowId, outboxStatus);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull ObservationOutboxMessage message, final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        save(message);
    }

    @Transactional
    public void deleteApprovalMessageByOutboxStatusAndSagaStatusIn(
            final @NonNull OutboxStatus outboxStatus, final SagaStatus @NonNull ... statuses
    ) {
        observationOutboxRepository.deleteByTypeAndOutboxStatusAndSagaStatusIn(INTEGRATION_SAGA_NAME,outboxStatus, statuses);
    }

    @Transactional
    public void deleteObservationMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        observationOutboxRepository.deleteByTypeAndOutboxStatus(OBSERVATION_FLOW_NAME, outboxStatus);
    }

    @Transactional
    public void deleteProfitReleaseMessagesByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        observationOutboxRepository.deleteByTypeAndOutboxStatus(PROFIT_RELEASE_FLOW_NAME, outboxStatus);
    }

    private @NonNull String createPayload(final @NonNull Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new IntegrationDomainException("EventPayload 직렬화에 실패했습니다.", e);
        }
    }
}
