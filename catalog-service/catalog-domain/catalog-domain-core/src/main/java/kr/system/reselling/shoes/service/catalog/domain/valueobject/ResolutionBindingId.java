package kr.system.reselling.shoes.service.catalog.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;

public final class ResolutionBindingId
        extends BaseIdentifier<ResolutionBindingId.Value> {

    public ResolutionBindingId(
            final @NonNull ResolutionId resolutionId,
            final @NonNull CatalogBindingId catalogBindingId) {
        super(new Value(resolutionId, catalogBindingId));
    }

    public record Value(
            @NonNull ResolutionId resolutionId,
            @NonNull CatalogBindingId catalogBindingId) {
    }
}
