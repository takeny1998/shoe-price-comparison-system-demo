package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public sealed interface ResolutionVariant
        permits ResolutionVariant.Article,
        ResolutionVariant.Size {

    final class Article implements ResolutionVariant {

        private final BrandCode brandCode;
        private CatalogEntryId catalogEntryId;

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

        @Override
        public boolean matches(
                final @NonNull CatalogEntryVariant catalogVariant,
                final @NonNull BindingText resolutionText,
                final @NonNull BindingText bindingText) {

            if (!(catalogVariant
                    instanceof CatalogEntryVariant.Article article)) {
                return false;
            }

            return Objects.equals(
                            brandCode,
                            article.brandCode())
                    && resolutionText.value()
                            .contains(
                                    bindingText.value());
        }

        @Override
        public @NonNull ResolutionStatus calculateStatus(
                final @NonNull List<ResolutionBinding> bindings) {
            if (bindings.isEmpty()) {
                catalogEntryId = null;
                return ResolutionStatus.PENDING;
            }

            final List<CatalogEntryId> activeOwners = new ArrayList<>();
            for (final ResolutionBinding binding : bindings) {
                if (binding.getStatus() != ResolutionStatus.UNRESOLVED
                        && !activeOwners.contains(binding.getCatalogEntryId())) {
                    activeOwners.add(binding.getCatalogEntryId());
                }
            }

            if (activeOwners.size() == 1) {
                final CatalogEntryId ownerId = activeOwners.getFirst();
                for (final ResolutionBinding binding : bindings) {
                    if (binding.getStatus() == ResolutionStatus.PENDING
                            && ownerId.equals(binding.getCatalogEntryId())) {
                        binding.updateStatus(ResolutionStatus.RESOLVED);
                    }
                }
            }

            final List<CatalogEntryId> resolvedOwners = new ArrayList<>();
            for (final ResolutionBinding binding : bindings) {
                if (binding.getStatus() == ResolutionStatus.RESOLVED
                        && !resolvedOwners.contains(binding.getCatalogEntryId())) {
                    resolvedOwners.add(binding.getCatalogEntryId());
                }
            }
            catalogEntryId = resolvedOwners.isEmpty()
                    ? null
                    : resolvedOwners.getFirst();

            return calculateBindingStatus(bindings);
        }
    }

    final class Size implements ResolutionVariant {

        private static final String UNICODE_FRACTIONS =
                "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅐⅑⅒⅛⅜⅝⅞";

        private List<CatalogEntryId> catalogEntryIds;

        public Size(final @NonNull List<CatalogEntryId> catalogEntryIds) {
            this.catalogEntryIds = List.copyOf(catalogEntryIds);
        }

        public @NonNull List<CatalogEntryId> catalogEntryIds() {
            return List.copyOf(catalogEntryIds);
        }

        @Override
        public boolean matches(
                final @NonNull CatalogEntryVariant catalogVariant,
                final @NonNull BindingText resolutionText,
                final @NonNull BindingText bindingText) {

            if (!(catalogVariant
                    instanceof CatalogEntryVariant.Size)) {
                return false;
            }

            final String continuation =
                    "0-9."
                            + UNICODE_FRACTIONS
                            + "/";

            final Pattern pattern = Pattern.compile(
                    "(?<![" + continuation + "])"
                            + Pattern.quote(
                                    bindingText.value())
                            + "(?![" + continuation + "])"
                            + "(?!\\s+(?:\\d+\\s*/\\s*\\d+|["
                            + UNICODE_FRACTIONS
                            + "]))");

            return pattern.matcher(
                            resolutionText.value())
                    .find();
        }

        @Override
        public @NonNull ResolutionStatus calculateStatus(
                final @NonNull List<ResolutionBinding> bindings) {
            final List<CatalogEntryId> targets = new ArrayList<>();
            for (final ResolutionBinding binding : bindings) {
                if (binding.getStatus() != ResolutionStatus.RESOLVED) {
                    continue;
                }
                if (!targets.contains(binding.getCatalogEntryId())) {
                    targets.add(binding.getCatalogEntryId());
                }
            }
            catalogEntryIds = List.copyOf(targets);
            return calculateBindingStatus(bindings);
        }
    }

    @NonNull ResolutionStatus calculateStatus(@NonNull List<ResolutionBinding> bindings);

    boolean matches(
            @NonNull CatalogEntryVariant catalogVariant,
            @NonNull BindingText resolutionText,
            @NonNull BindingText bindingText);

    private static @NonNull ResolutionStatus calculateBindingStatus(
            final @NonNull List<ResolutionBinding> bindings) {
        if (bindings.isEmpty()) {
            return ResolutionStatus.PENDING;
        }
        for (final ResolutionBinding binding : bindings) {
            if (binding.getStatus() == ResolutionStatus.PENDING) {
                return ResolutionStatus.PENDING;
            }
        }
        for (final ResolutionBinding binding : bindings) {
            if (binding.getStatus() == ResolutionStatus.RESOLVED) {
                return ResolutionStatus.RESOLVED;
            }
        }
        return ResolutionStatus.UNRESOLVED;
    }
}
