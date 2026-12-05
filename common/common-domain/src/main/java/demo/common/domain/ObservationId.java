package demo.common.domain;

import java.util.Objects;
import java.util.UUID;

public record ObservationId(UUID value) {
    public ObservationId {
        Objects.requireNonNull(value);
    }
}
