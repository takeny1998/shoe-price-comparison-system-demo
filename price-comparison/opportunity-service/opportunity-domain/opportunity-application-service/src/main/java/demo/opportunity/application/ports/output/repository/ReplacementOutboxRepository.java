package demo.opportunity.application.ports.output.repository;

import demo.opportunity.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementOutboxRepository {
    Optional<ReplacementOutboxMessage> findResponse(UUID sagaId, String type);

    void queueResponse(ReplacementOutboxMessage response);

    void saveResponse(ReplacementOutboxMessage response);

    List<ReplacementOutboxMessage> findResponsesByOutboxStatus(OutboxStatus status);

    void updateResponseStatus(UUID messageId, OutboxStatus status);
}
