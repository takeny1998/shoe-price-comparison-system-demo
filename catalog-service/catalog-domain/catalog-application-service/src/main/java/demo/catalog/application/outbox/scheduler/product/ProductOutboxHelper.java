package demo.catalog.application.outbox.scheduler.product;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ProductOutboxHelper {
    private final ProductOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<ProductOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findByTypeAndStatus(ProductOutboxMessage.PRODUCT_REINTEGRATION_FLOW_NAME, status);
    }

    @Transactional
    public void updateOutboxMessage(final ProductOutboxMessage message, final OutboxStatus status) {
        repository.updateInterpretationStatus(message.messageId(), status);
    }

    @Transactional
    public void saveRequestOutboxMessage(final UUID flowId, final InterpretationPayload payload) {
        repository.saveInterpretation(new ProductOutboxMessage(UUID.randomUUID(), flowId, ProductOutboxMessage.PRODUCT_REINTEGRATION_FLOW_NAME, payload));
    }

    @Transactional
    public void saveChanged(final List<InterpretationPayload> payloads) {
        for (final InterpretationPayload payload : payloads) {
            saveRequestOutboxMessage(UUID.randomUUID(), payload);
        }
    }
}
