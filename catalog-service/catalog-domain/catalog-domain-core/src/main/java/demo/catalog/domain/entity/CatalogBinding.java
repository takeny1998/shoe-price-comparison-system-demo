package demo.catalog.domain.entity;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;
import java.util.UUID;

public final class CatalogBinding {
    private CatalogBindingId id;
    private final BindingText text;

    public CatalogBinding(final CatalogBindingId id, final BindingText text) {
        this.id = id;
        this.text = text;
    }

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
