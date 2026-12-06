package demo.catalog.domain.entity;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;
import java.util.UUID;

@AllArgsConstructor
public final class CatalogBinding {
    private @Nullable CatalogBindingId id;
    @Getter
    @Accessors(fluent = true)
    private final BindingText text;

    public CatalogBindingId id() {
        return Objects.requireNonNull(id, "CatalogBinding.id 초기화가 필요합니다.");
    }

    public void initializeIfNot() {
        if (id == null) {
            id = new CatalogBindingId(UUID.randomUUID());
        }
    }
}
