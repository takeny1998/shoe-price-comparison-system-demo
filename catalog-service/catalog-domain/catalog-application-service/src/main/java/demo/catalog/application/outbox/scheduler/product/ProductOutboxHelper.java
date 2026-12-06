package demo.catalog.application.outbox.scheduler.product;

import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.outbox.OutboxStatus;
import java.util.List;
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
}
