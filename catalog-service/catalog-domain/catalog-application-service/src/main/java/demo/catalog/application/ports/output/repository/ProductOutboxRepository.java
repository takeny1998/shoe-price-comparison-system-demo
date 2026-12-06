package demo.catalog.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProductOutboxRepository {
    void saveInterpretation(InterpretationRequest request);

    List<InterpretationRequest> findInterpretationsByOutboxStatus(OutboxStatus status);

    void updateInterpretationStatus(UUID messageId, OutboxStatus status);

    record InterpretationRequest(UUID messageId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId target, Instant changedAt) {}
}
