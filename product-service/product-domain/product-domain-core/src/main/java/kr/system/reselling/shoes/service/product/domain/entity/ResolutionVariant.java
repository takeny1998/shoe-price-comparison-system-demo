package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;

import java.util.List;

public sealed interface ResolutionVariant
        permits ResolutionVariant.Article,
        ResolutionVariant.Size {

    final class Article implements ResolutionVariant {

        private final BrandCode brandCode;
        private final @Nullable CatalogEntryId catalogEntryId;

        public Article(
                final @NonNull BrandCode brandCode,
                final @Nullable CatalogEntryId catalogEntryId) {
            this.brandCode = brandCode;
            this.catalogEntryId = catalogEntryId;
        }

        public @NonNull BrandCode brandCode() {
            return brandCode;
        }

        public @Nullable CatalogEntryId catalogEntryId() {
            return catalogEntryId;
        }

    }

    final class Size implements ResolutionVariant {

        private final List<CatalogEntryId> catalogEntryIds;

        public Size(final @NonNull List<CatalogEntryId> catalogEntryIds) {
            this.catalogEntryIds = List.copyOf(catalogEntryIds);
        }

        public @NonNull List<CatalogEntryId> catalogEntryIds() {
            return List.copyOf(catalogEntryIds);
        }

    }
}
