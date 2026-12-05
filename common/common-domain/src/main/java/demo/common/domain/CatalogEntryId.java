package demo.common.domain;

import java.util.Objects;
import java.util.UUID;

public record CatalogEntryId(UUID value) {
    public CatalogEntryId {
        Objects.requireNonNull(value);
    }
}
