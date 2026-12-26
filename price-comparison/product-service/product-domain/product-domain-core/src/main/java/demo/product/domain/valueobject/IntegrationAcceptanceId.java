package demo.product.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class IntegrationAcceptanceId extends BaseIdentifier<UUID> {
    public IntegrationAcceptanceId(final UUID value) {
        super(value);
    }
}
