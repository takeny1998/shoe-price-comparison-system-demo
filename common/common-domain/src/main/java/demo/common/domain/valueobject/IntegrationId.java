package demo.common.domain.valueobject;

import java.util.UUID;

public final class IntegrationId extends BaseIdentifier<UUID> {
    public IntegrationId(final UUID value) {
        super(value);
    }
}
