package demo.catalog.application.ports.output;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CatalogInterpretationStore {
    List<BindingReference> findByBindingIds(List<CatalogBindingId> bindingIds);

    void rememberAndQueue(BindingReference reference, InterpretationRequest request);

    List<InterpretationRequest> pendingInterpretations();

    void markInterpretationPublished(UUID messageId);

    record BindingReference(CatalogBindingId bindingId, ProductId productId, ObservationId observationId) {}

    record InterpretationRequest(UUID messageId, UUID flowId, ProductId productId, ObservationId observationId,
                                 CatalogEntryId target, Instant changedAt) {}
}
