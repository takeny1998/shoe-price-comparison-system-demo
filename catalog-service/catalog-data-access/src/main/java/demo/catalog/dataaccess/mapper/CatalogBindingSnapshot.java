package demo.catalog.dataaccess.mapper;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import lombok.Builder;

@Builder
public record CatalogBindingSnapshot(CatalogBindingId id, BindingText text) {}
