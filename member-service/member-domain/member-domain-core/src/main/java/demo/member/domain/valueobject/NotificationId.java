package demo.member.domain.valueobject;

import demo.common.domain.valueobject.BaseIdentifier;
import java.util.UUID;

public final class NotificationId extends BaseIdentifier<UUID> {
    public NotificationId(final UUID value) {
        super(value);
    }
}
