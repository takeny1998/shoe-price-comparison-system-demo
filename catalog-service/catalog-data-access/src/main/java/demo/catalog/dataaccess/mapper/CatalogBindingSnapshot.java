package demo.catalog.dataaccess.mapper;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;

public record CatalogBindingSnapshot(CatalogBindingId id, BindingText text) {}
