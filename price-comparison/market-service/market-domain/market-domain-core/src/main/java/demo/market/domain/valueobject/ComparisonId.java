package demo.market.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class ComparisonId extends BaseIdentifier<UUID> {
    public ComparisonId(final UUID value) {
        super(value);
    }
}
