package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.saga.integration.SagaConstants;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProfitCalculationRequest;
import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.ProductOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductOutboxHelper {
    private final ProductOutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public @NonNull Optional<ProductOutboxMessage> getBySagaId(final @NonNull UUID sagaId, final @NonNull String type) {
        return repository.findBySagaIdAndType(sagaId, type);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<ProductOutboxMessage> getByMemberChannelFlow(
            final @NonNull UUID memberId, final @NonNull NotificationChannel channel, final @NonNull UUID flowId) {
        return repository.findByMemberChannelFlowAndType(memberId, channel, flowId,
                SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME);
    }

    @Transactional(readOnly = true)
    public Optional<List<ProductOutboxMessage>> getByOutboxStatus(final @NonNull OutboxStatus status) {
        return repository.findByTypeAndOutboxStatus(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME, status);
    }

    @Transactional
    public void saveRequestOutboxMessage(
            final @NonNull CreationRequest candidate,
            final @NonNull ProfitCalculationRequest request) {
        save(ProductOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(UUID.randomUUID())
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .memberId(candidate.memberId())
                .channel(candidate.channel())
                .flowId(candidate.flowId())
                .payload(serialize(request))
                .profitCalculationStatus(ProfitCalculationStatus.PENDING)
                .sagaStatus(SagaStatus.STARTED)
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(clock.instant())
                .processedAt(null)
                .build());
    }

    @Transactional
    public void save(final @NonNull ProductOutboxMessage message) {
        repository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull ProductOutboxMessage message, final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        save(message);
    }

    @Transactional
    public void deleteCompletedTerminalMessages() {
        repository.deleteByTypeAndOutboxStatusAndSagaStatusIn(
                SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME,
                OutboxStatus.COMPLETED,
                List.of(SagaStatus.SUCCEEDED, SagaStatus.FAILED));
    }

    public @NonNull String serialize(final @NonNull Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new MemberApplicationException("Could not create ProductOutbox payload json", exception);
        }
    }

    public <T> T deserialize(final @NonNull String payload, final @NonNull Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JacksonException exception) {
            throw new MemberApplicationException("Could not read ProductOutbox payload json", exception);
        }
    }

    public ProfitCalculationRequest readPayload(final @NonNull ProductOutboxMessage message) {
        return deserialize(message.getPayload(), ProfitCalculationRequest.class);
    }

    public java.time.Instant now() {
        return clock.instant();
    }
}
