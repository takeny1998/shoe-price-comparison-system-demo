package demo.common.domain.valueobject;

import java.util.UUID;

public final class ReplacementId extends BaseIdentifier<UUID> {
    public ReplacementId(final UUID value) {
        super(value);
    }
}
