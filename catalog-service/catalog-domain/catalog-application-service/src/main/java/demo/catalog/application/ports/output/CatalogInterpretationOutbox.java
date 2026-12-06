package demo.catalog.application.ports.output;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CatalogInterpretationOutbox {
    void saveInterpretation(InterpretationRequest request);

    List<InterpretationRequest> pendingInterpretations();

    void markInterpretationPublished(UUID messageId);

    record InterpretationRequest(UUID messageId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId target, Instant changedAt) {}
}
