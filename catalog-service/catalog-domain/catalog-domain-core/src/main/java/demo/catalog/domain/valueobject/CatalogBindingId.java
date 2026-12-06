package demo.catalog.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class CatalogBindingId extends BaseIdentifier<UUID> {
    public CatalogBindingId(final UUID value) {
        super(value);
    }
}
