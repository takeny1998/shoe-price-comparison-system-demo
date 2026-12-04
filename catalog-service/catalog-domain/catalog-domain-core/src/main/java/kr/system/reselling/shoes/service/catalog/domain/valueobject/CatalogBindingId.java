package kr.system.reselling.shoes.service.catalog.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class CatalogBindingId extends BaseIdentifier<UUID> {

    public CatalogBindingId(final @NonNull UUID value) {
        super(value);
    }
}
