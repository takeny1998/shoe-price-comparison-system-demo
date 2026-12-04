package kr.system.reselling.shoes.service.integration.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public class TrackingId extends BaseIdentifier<UUID> {

    public TrackingId(final @NonNull UUID value) {
        super(value);
    }
}
