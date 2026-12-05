package demo.catalog.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record CatalogBindingId(UUID value) {
    public CatalogBindingId {
        Objects.requireNonNull(value);
    }
}
