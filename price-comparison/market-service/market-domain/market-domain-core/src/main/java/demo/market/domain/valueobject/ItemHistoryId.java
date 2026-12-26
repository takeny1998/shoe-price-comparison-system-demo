package demo.market.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class ItemHistoryId extends BaseIdentifier<UUID> {
    public ItemHistoryId(final UUID value) {
        super(value);
    }
}
