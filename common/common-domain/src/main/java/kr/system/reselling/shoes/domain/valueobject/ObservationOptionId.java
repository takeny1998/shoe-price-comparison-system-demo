package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class ObservationOptionId extends BaseIdentifier<UUID> {
    public ObservationOptionId(final @NonNull UUID id) {
        super(id);
    }
}
