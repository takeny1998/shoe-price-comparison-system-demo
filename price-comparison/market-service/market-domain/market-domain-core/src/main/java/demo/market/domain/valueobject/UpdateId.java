package demo.market.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class UpdateId extends BaseIdentifier<UUID> {
    public UpdateId(final UUID value) {
        super(value);
    }
}
