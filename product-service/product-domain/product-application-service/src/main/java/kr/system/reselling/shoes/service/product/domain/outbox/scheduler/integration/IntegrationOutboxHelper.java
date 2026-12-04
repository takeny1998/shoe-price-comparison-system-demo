package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.IntegrationOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.observation.FlowConstants.OBSERVATION_FLOW_NAME;
import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;

@Component
@RequiredArgsConstructor
public class IntegrationOutboxHelper {

    private final IntegrationOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public void saveResponseOutboxMessage(final @NonNull IntegrationEventPayload payload,
                                          final @NonNull IntegrationApprovalStatus acceptanceStatus,
                                          final @NonNull OutboxStatus outboxStatus,
                                          final @NonNull UUID sagaId) {
        save(IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .createdAt(payload.createdAt())
                .processedAt(clock.instant())
                .type(INTEGRATION_SAGA_NAME)
                .payload(createPayload(payload))
                .integrationApprovalStatus(acceptanceStatus)
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public void saveRequestOutboxMessage(final @NonNull ProductIntegrationEventPayload payload,
                                         final @NonNull OutboxStatus outboxStatus,
                                         final @NonNull UUID flowId) {
        save(IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(flowId)
                .type(OBSERVATION_FLOW_NAME)
                .payload(createPayload(payload))
                .outboxStatus(outboxStatus)
                .createdAt(clock.instant())
                .build());
    }

    @Transactional
    public void saveRequestOutboxMessages(
            final @NonNull List<ProductIntegrationEventPayload> payloads) {
        if (payloads.isEmpty()) {
            return;
        }
        final List<IntegrationOutboxMessage> messages = payloads.stream()
                .map(payload -> IntegrationOutboxMessage.builder()
                        .id(UUID.randomUUID())
                        .flowId(UUID.randomUUID())
                        .type(OBSERVATION_FLOW_NAME)
                        .payload(createPayload(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .createdAt(clock.instant())
                        .build())
                .toList();
        outboxRepository.saveAll(messages);
    }

    @Transactional
    public @NonNull IntegrationOutboxMessage save(final @NonNull IntegrationOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull IntegrationOutboxMessage message, final @NonNull OutboxStatus outboxStatus) {
        message.setOutboxStatus(outboxStatus);
        save(message);
    }

    @Transactional(readOnly = true)
    public Optional<List<IntegrationOutboxMessage>> getRequestOutboxMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        return outboxRepository.findByTypeOutboxStatus(OBSERVATION_FLOW_NAME, outboxStatus);
    }

    @Transactional
    public void deleteRequestOutboxMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        outboxRepository.deleteByTypeOutboxStatus(OBSERVATION_FLOW_NAME, outboxStatus);
    }

    @Transactional(readOnly = true)
    public Optional<List<IntegrationOutboxMessage>> getApprovalResponseOutboxMessageByOutboxStatus(
            final @NonNull OutboxStatus outboxStatus) {
        return outboxRepository.findByTypeOutboxStatus(INTEGRATION_SAGA_NAME, outboxStatus);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<IntegrationOutboxMessage> getCompletedApprovalResponseBySagaIdAndApprovalStatus(
            final @NonNull UUID sagaId,
            final @NonNull IntegrationApprovalStatus approvalStatus
    ) {
        return outboxRepository.findByTypeAndSagaIdAndApprovalStatusAndOutboxStatus(
                INTEGRATION_SAGA_NAME,
                sagaId,
                approvalStatus,
                OutboxStatus.COMPLETED
        );
    }

    @Transactional
    public void deleteApprovalResponseOutboxMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        outboxRepository.deleteByTypeOutboxStatus(INTEGRATION_SAGA_NAME, outboxStatus);
    }

    private @NonNull String createPayload(final @NonNull Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new ProductApplicationException("IntegrationEventPayload 직렬화에 실패했습니다.", exception);
        }
    }
}
