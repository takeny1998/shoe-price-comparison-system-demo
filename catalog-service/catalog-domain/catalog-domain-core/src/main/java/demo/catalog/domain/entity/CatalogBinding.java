package demo.catalog.domain.entity;

import demo.common.domain.entity.BaseEntity;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import java.util.UUID;
import lombok.Builder;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import demo.catalog.domain.exception.CatalogEntryDomainException;

@Accessors(fluent = true)
public final class CatalogBinding extends BaseEntity<@Nullable CatalogBindingId> {
    @Getter
    private final BindingText text;

    @Builder
    public CatalogBinding(final @Nullable CatalogBindingId id, final BindingText text) {
        super(id);
        this.text = text;
    }

    public void initializeIfNot() {
        if (id() == null) {
            setId(new CatalogBindingId(UUID.randomUUID()));
        }
    }

    public CatalogBindingId bindingId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new CatalogEntryDomainException("등록된 바인딩의 ID가 필요합니다."));
    }
}
