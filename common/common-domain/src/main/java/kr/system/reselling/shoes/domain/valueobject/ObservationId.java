package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class ObservationId extends BaseIdentifier<UUID> {
    public ObservationId(final @NonNull UUID id) {
        super(id);
    }
}
