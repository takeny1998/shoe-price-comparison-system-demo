package demo.catalog.domain.entity;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;

import java.util.UUID;

public final class CatalogBinding {
    private CatalogBindingId id;
    private final BindingText bindingText;

    public CatalogBinding(CatalogBindingId id, BindingText bindingText) {
        this.id = id;
        this.bindingText = bindingText;
    }

    public CatalogBindingId id() {
        return id;
    }

    public BindingText bindingText() {
        return bindingText;
    }

    public void initialize() {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 바인딩입니다.");
        }
        id = new CatalogBindingId(UUID.randomUUID());
    }

    public void initializeIfNot() {
        if (id == null) {
            initialize();
        }
    }
}
