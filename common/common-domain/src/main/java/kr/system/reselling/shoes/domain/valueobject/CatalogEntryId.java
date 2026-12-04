package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class CatalogEntryId extends BaseIdentifier<UUID> {

    public CatalogEntryId(final @NonNull UUID value) {
        super(value);
    }
}
