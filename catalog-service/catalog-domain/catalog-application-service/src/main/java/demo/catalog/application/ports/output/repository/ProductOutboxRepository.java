package demo.catalog.application.ports.output.repository;

import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;

public interface ProductOutboxRepository {
    void saveInterpretation(InterpretationRequest request);

    List<InterpretationRequest> findInterpretationsByOutboxStatus(OutboxStatus status);

    void updateInterpretationStatus(UUID messageId, OutboxStatus status);
}
