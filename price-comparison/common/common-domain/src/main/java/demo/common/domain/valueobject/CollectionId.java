package demo.common.domain.valueobject;

import java.util.UUID;

public final class CollectionId extends BaseIdentifier<UUID> {
    public CollectionId(final UUID value) {
        super(value);
    }
}
