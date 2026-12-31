package demo.replacement.application.outbox.model.collection;

import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record CollectionOutboxMessage(
        UUID messageId,

        UUID flowId,

        UUID sagaId,

        UUID replacementId,

        Instant createdAt,

        String type,

        String payload,

        SagaStatus sagaStatus,

        OutboxStatus outboxStatus) {
    public static final String APPROVAL = "REPLACEMENT_APPROVAL";

    public CollectionOutboxMessage withSaga(final SagaStatus next) {
        return CollectionOutboxMessage.builder()
                .messageId(messageId)
                .flowId(flowId)
                .sagaId(sagaId)
                .replacementId(replacementId)
                .createdAt(createdAt)
                .type(type)
                .payload(payload)
                .sagaStatus(next)
                .outboxStatus(outboxStatus)
                .build();
    }
}
