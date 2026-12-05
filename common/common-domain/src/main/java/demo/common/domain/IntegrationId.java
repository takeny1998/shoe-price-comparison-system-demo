package demo.common.domain;

import java.util.Objects;
import java.util.UUID;

public record IntegrationId(UUID value) {
    public IntegrationId {
        Objects.requireNonNull(value);
    }
}
