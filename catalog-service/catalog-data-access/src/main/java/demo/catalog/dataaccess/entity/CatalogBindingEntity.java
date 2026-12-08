package demo.catalog.dataaccess.entity;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import lombok.Builder;

@Builder
public record CatalogBindingEntity(
        CatalogBindingId id,
        BindingText text) {}
