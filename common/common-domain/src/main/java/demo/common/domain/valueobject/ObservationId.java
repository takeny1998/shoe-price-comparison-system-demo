package demo.common.domain.valueobject;

import java.util.UUID;

public final class ObservationId extends BaseIdentifier<UUID> {
    public ObservationId(final UUID value) {
        super(value);
    }
}
