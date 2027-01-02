package demo.replacement.application.outbox.model.market;

import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;

import lombok.Builder;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Builder
public record MarketOutboxMessage(
        UUID messageId,

        UUID flowId,

        UUID sagaId,

        UUID replacementId,

        Instant createdAt,

        String type,

        String payload,

        @Nullable UUID updateId,

        SagaStatus sagaStatus,

        OutboxStatus outboxStatus) {
    public static final String UPDATE = "UPDATE";
    public static final String CANCELLATION = "UPDATE_CANCELLATION";
    public static final String CONFIRM = "UPDATE_CONFIRM";

    public MarketOutboxMessage withSaga(final SagaStatus next, final @Nullable UUID nextUpdateId) {
        return MarketOutboxMessage.builder()
                .messageId(messageId)
                .flowId(flowId)
                .sagaId(sagaId)
                .replacementId(replacementId)
                .createdAt(createdAt)
                .type(type)
                .payload(payload)
                .updateId(nextUpdateId)
                .sagaStatus(next)
                .outboxStatus(outboxStatus)
                .build();
    }
}
