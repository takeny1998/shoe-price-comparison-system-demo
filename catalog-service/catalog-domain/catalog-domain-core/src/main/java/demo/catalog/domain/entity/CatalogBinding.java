package demo.catalog.domain.entity;

import demo.common.domain.entity.BaseEntity;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class CatalogBinding extends BaseEntity<CatalogBindingId> {
    @Getter
    private final BindingText text;

    @Builder
    public CatalogBinding(final CatalogBindingId id, final BindingText text) {
        super(id);
        this.text = text;
    }

    public record Draft(BindingText text) {
        public CatalogBinding initialize() {
            return new CatalogBinding(new CatalogBindingId(UUID.randomUUID()), text);
        }
    }
}
