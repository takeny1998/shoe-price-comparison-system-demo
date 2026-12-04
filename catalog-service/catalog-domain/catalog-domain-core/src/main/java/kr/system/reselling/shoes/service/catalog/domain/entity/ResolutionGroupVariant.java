package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;

public sealed interface ResolutionGroupVariant
        permits ResolutionGroupVariant.Article,
        ResolutionGroupVariant.Size {

    record Article(@NonNull BrandCode brandCode) implements ResolutionGroupVariant {
    }

    record Size() implements ResolutionGroupVariant {
    }
}
