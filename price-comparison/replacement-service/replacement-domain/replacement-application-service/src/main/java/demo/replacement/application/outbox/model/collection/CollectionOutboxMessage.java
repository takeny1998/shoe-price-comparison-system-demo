package demo.replacement.application.outbox.model.collection;

import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.UUID;

public record CollectionOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, UUID replacementId,
                                      Instant createdAt, String type, String payload,
                                      SagaStatus sagaStatus, OutboxStatus outboxStatus) {
    public static final String APPROVAL = "REPLACEMENT_APPROVAL";

    public CollectionOutboxMessage withSaga(final SagaStatus next) {
        return new CollectionOutboxMessage(messageId, flowId, sagaId, replacementId, createdAt, type, payload,
                next, outboxStatus);
    }
}
