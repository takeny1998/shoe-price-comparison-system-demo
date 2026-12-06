package demo.catalog.domain.entity;

import lombok.AllArgsConstructor;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;
import java.util.UUID;

@AllArgsConstructor
public final class CatalogBinding {
    private CatalogBindingId id;
    private final BindingText text;

    public CatalogBindingId id() {
        return id;
    }

    public BindingText text() {
        return text;
    }

    public void initializeIfNot() {
        if (id == null) {
            id = new CatalogBindingId(UUID.randomUUID());
        }
    }
}
