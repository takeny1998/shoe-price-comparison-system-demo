package demo.market.application.outbox.scheduler.replacement;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.market.application.ports.output.repository.ReplacementOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class ReplacementOutboxHelper {
    private final ReplacementOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<ReplacementOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findResponsesByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxStatus(final ReplacementOutboxMessage message, final OutboxStatus status) {
        repository.updateResponseStatus(message.messageId(), status);
    }

    @Transactional
    public void saveResponseOutboxMessage(
            final UUID flowId,
            final UUID sagaId,
            final UpdateResponseEventPayload payload,
            final Instant createdAt) {
        repository.saveResponse(
                ReplacementOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .createdAt(createdAt)
                        .type(
                                payload.status() == UpdateStatus.CANCELLED
                                        ? ReplacementOutboxMessage.CANCELLATION_RESPONSE
                                        : ReplacementOutboxMessage.UPDATE_RESPONSE)
                        .payload(OutboxJson.write(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional
    public boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ReplacementOutboxMessage> response =
                repository.findResponse(
                        sagaId,
                        cancellation
                                ? ReplacementOutboxMessage.CANCELLATION_RESPONSE
                                : ReplacementOutboxMessage.UPDATE_RESPONSE);
        response.ifPresent(repository::queueResponse);
        return response.isPresent();
    }
}
