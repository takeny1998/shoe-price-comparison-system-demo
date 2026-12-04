package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.member;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.saga.integration.SagaConstants;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.MemberOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MemberOutboxHelper {

    private final MemberOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public void saveResponseOutboxMessage(
            final @NonNull MemberEventPayload payload) {
        save(MemberOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(payload.sagaId())
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .payload(createPayload(payload))
                .profitCalculationStatus(payload.profitCalculationStatus())
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(clock.instant())
                .processedAt(null)
                .build());
    }

    @Transactional
    public @NonNull MemberOutboxMessage save(final @NonNull MemberOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(
            final @NonNull MemberOutboxMessage message,
            final @NonNull OutboxStatus outboxStatus) {
        message.setOutboxStatus(outboxStatus);
        if (outboxStatus == OutboxStatus.COMPLETED
                || outboxStatus == OutboxStatus.FAILED) {
            message.setProcessedAt(clock.instant());
        }
        save(message);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<MemberOutboxMessage> getBySagaId(
            final @NonNull UUID sagaId,
            final @NonNull String type) {
        return outboxRepository.findByTypeAndSagaId(type, sagaId);
    }

    @Transactional(readOnly = true)
    public Optional<List<MemberOutboxMessage>> getByTypeAndOutboxStatus(
            final @NonNull String type,
            final @NonNull OutboxStatus outboxStatus) {
        return outboxRepository.findByTypeAndOutboxStatus(type, outboxStatus);
    }

    @Transactional
    public void deleteByTypeAndOutboxStatus(
            final @NonNull String type,
            final @NonNull OutboxStatus outboxStatus) {
        outboxRepository.deleteByTypeAndOutboxStatus(type, outboxStatus);
    }

    private @NonNull String createPayload(final @NonNull Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (final JacksonException exception) {
            throw new ProductApplicationException(
                    "MemberEventPayload 직렬화에 실패했습니다.",
                    exception);
        }
    }
}
