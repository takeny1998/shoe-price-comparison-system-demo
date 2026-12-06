package demo.catalog.application.ports.output;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import java.util.List;

public interface CatalogBindingReferenceRepository {
    List<BindingReference> findByBindingIds(List<CatalogBindingId> bindingIds);

    void saveReference(BindingReference reference);

    record BindingReference(CatalogBindingId bindingId, ProductId productId, ObservationId observationId) {}
}
