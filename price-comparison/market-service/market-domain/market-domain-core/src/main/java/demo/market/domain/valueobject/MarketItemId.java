package demo.market.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class MarketItemId extends BaseIdentifier<UUID> {
    public MarketItemId(final UUID value) {
        super(value);
    }
}
