package demo.catalog.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import java.util.UUID;

@AllArgsConstructor
@Accessors(fluent = true)
public final class CatalogBinding {
    @Getter
    private final CatalogBindingId id;
    @Getter
    private final BindingText text;

    public record Draft(BindingText text) {
        public CatalogBinding initialize() {
            return new CatalogBinding(new CatalogBindingId(UUID.randomUUID()), text);
        }
    }
}
