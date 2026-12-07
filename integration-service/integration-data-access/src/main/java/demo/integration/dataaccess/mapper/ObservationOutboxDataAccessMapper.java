package demo.integration.dataaccess.mapper;

import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

public final class ObservationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final ObservationOutboxMessage<?> message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .type(message.type())
                .saga(message.saga())
                .payload(message.payload())
                .build();
    }

    public ObservationOutboxMessage<?> toDomain(final Snapshot snapshot) {
        return new ObservationOutboxMessage<>(snapshot.messageId(), snapshot.flowId(), snapshot.type(), snapshot.saga(), snapshot.payload());
    }

    @Builder
    public record Snapshot(UUID messageId, UUID flowId, ObservationOutboxMessage.Type type, Optional<ApprovalSaga> saga, ObservationOutboxMessage.Payload payload) {}
}
