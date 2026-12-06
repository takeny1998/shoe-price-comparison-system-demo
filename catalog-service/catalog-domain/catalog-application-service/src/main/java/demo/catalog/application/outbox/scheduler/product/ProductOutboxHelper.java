package demo.catalog.application.outbox.scheduler.product;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxHelper {
    private final ProductOutboxRepository repository;

    public List<InterpretationRequest> findByOutboxStatus(final OutboxStatus status) {
        return repository.findInterpretationsByOutboxStatus(status);
    }

    public void updateOutboxMessage(final InterpretationRequest message, final OutboxStatus status) {
        repository.updateInterpretationStatus(message.messageId(), status);
    }

    public void saveRequestOutboxMessage(final UUID flowId, final InterpretationPayload payload) {
        repository.saveInterpretation(new InterpretationRequest(UUID.randomUUID(), flowId, payload));
    }

    public void saveChanged(final List<InterpretationPayload> payloads) {
        for (final InterpretationPayload payload : payloads) {
            saveRequestOutboxMessage(UUID.randomUUID(), payload);
        }
    }
}
