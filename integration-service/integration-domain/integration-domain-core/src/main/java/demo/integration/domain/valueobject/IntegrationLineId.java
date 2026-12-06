package demo.integration.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class IntegrationLineId extends BaseIdentifier<UUID> {
    public IntegrationLineId(final UUID value) {
        super(value);
    }
}
