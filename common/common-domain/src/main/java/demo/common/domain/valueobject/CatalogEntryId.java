package demo.common.domain.valueobject;

import java.util.UUID;

public final class CatalogEntryId extends BaseIdentifier<UUID> {
    public CatalogEntryId(final UUID value) {
        super(value);
    }
}
