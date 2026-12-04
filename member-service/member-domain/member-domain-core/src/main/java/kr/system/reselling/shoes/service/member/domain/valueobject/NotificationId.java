package kr.system.reselling.shoes.service.member.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class NotificationId extends BaseIdentifier<UUID> {
    public NotificationId(final @NonNull UUID value) {
        super(value);
    }
}
