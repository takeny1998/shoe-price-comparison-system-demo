package demo.opportunity.application.outbox.scheduler.replacement;

import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.opportunity.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.opportunity.application.ports.output.repository.ReplacementOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementOutboxHelper {
    private final ReplacementOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<ReplacementOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findResponsesByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final ReplacementOutboxMessage message, final OutboxStatus status) {
        repository.updateResponseStatus(message.messageId(), status);
    }

    @Transactional
    public void saveResponseOutboxMessage(final UUID flowId, final UUID sagaId, final UpdateResponseEventPayload payload,
                                          final Instant createdAt) {
        repository.saveResponse(new ReplacementOutboxMessage(UUID.randomUUID(), flowId, sagaId, createdAt,
                payload.status() == ContributionStatus.CANCELLED ? ReplacementOutboxMessage.CANCELLATION_RESPONSE : ReplacementOutboxMessage.UPDATE_RESPONSE,
                OutboxJson.write(payload), OutboxStatus.STARTED));
    }

    @Transactional
    public boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ReplacementOutboxMessage> response = repository.findResponse(sagaId,
                cancellation ? ReplacementOutboxMessage.CANCELLATION_RESPONSE : ReplacementOutboxMessage.UPDATE_RESPONSE);
        response.ifPresent(repository::queueResponse);
        return response.isPresent();
    }
}
