package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;

public sealed interface CatalogEntryVariant
        permits CatalogEntryVariant.Article,
        CatalogEntryVariant.Size {

    record Article(@NonNull BrandCode brandCode) implements CatalogEntryVariant {
    }

    record Size() implements CatalogEntryVariant {
    }
}
