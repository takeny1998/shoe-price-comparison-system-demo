package demo.integration.dataaccess.entity;

import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ObservationOutboxEntity(
        UUID messageId,
        UUID flowId,
        ObservationOutboxMessage.Type type,
        Optional<ApprovalSagaEmbeddable> saga,
        ObservationOutboxMessage.Payload payload) {}
