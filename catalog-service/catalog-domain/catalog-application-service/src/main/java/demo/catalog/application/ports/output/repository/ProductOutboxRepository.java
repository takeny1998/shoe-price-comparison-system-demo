package demo.catalog.application.ports.output.repository;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProductOutboxRepository {
    void saveInterpretation(InterpretationRequest request);

    List<InterpretationRequest> pendingInterpretations();

    void markInterpretationPublished(UUID messageId);

    record InterpretationRequest(UUID messageId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId target, Instant changedAt) {}
}
