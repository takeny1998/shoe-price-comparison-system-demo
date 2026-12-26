package demo.common.domain.valueobject;

import java.util.UUID;

public final class ItemId extends BaseIdentifier<UUID> {
    public ItemId(final UUID value) {
        super(value);
    }
}
