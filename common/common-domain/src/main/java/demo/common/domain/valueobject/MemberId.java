package demo.common.domain.valueobject;

import java.util.UUID;

public final class MemberId extends BaseIdentifier<UUID> {
    public MemberId(final UUID value) {
        super(value);
    }
}
