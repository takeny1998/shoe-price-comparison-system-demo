package kr.system.reselling.shoes.service.catalog.domain.ports.input.service;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import lombok.Builder;

public interface CatalogApplicationService {

    enum ResolutionQueryType {
        ALL,
        ARTICLE,
        SIZE
    }

    @NonNull RegisterResult registerEntry(@NotNull @Valid @NonNull RegisterCommand command);

    @NonNull List<CatalogBindingResult> findBindings(@NotNull @NonNull UUID catalogEntryId);

    @NonNull CatalogBindingTransferResult transferBindings(@NotNull @Valid @NonNull TransferBindingsCommand command);

    void saveBindingMetadata(@NonNull List<ArticleBindingMetadata> metadata);

    @NonNull Optional<ArticleBindingMetadata> findBindingMetadata(@NonNull UUID catalogBindingId);

    @NonNull List<ArticleBindingMetadata> findAllBindingMetadata(@NonNull Set<UUID> catalogBindingIds);

    record RegisterCommand(
            @NotNull @NonNull Variant variant,
            @Nullable BrandCode brandCode,
            @NotEmpty @NonNull List<@NotNull @NotBlank String> bindings) {

        public RegisterCommand {
            bindings = bindings == null
                    ? null
                    : Collections.unmodifiableList(new ArrayList<>(bindings));
        }

        public enum Variant {
            ARTICLE,
            SIZE
        }

        @AssertTrue(
                message = "ARTICLE entries require brandCode and SIZE entries must not contain brandCode")
        public boolean hasValidBrandCode() {
            if (variant == null) {
                return true;
            }
            if (variant == Variant.ARTICLE) {
                return brandCode != null;
            }
            return brandCode == null;
        }

        @AssertTrue(message = "bindings must not contain duplicates")
        public boolean hasUniqueBindings() {
            if (bindings == null) {
                return true;
            }
            return bindings.stream().distinct().count() == bindings.size();
        }
    }

    sealed interface CatalogBindingResult
            permits ArticleCatalogBindingResult, SizeCatalogBindingResult {

        UUID catalogBindingId();

        UUID catalogEntryId();

        String type();

        String binding();
    }

    record ArticleCatalogBindingResult(
            @NonNull UUID catalogBindingId,
            @NonNull UUID catalogEntryId,
            @NonNull String type,
            @NonNull BrandCode brandCode,
            @NonNull String binding)
            implements CatalogBindingResult {
    }

    record SizeCatalogBindingResult(
            @NonNull UUID catalogBindingId,
            @NonNull UUID catalogEntryId,
            @NonNull String type,
            @NonNull String binding)
            implements CatalogBindingResult {
    }

    record RegisterResult(
            @NotNull @NonNull UUID catalogEntryId,
            @NotNull @NonNull List<CatalogBindingResult> bindings,
            @NotNull @NonNull List<@NotNull UUID> addedBindingIds) {

        public RegisterResult {
            bindings = List.copyOf(bindings);
            addedBindingIds = List.copyOf(addedBindingIds);
        }
    }

    @Builder(toBuilder = true)
    record TransferBindingsCommand(
            @NotNull @Nullable UUID sourceCatalogEntryId,
            @NotNull @Nullable UUID catalogEntryId) {

        @AssertTrue(message = "sourceCatalogEntryId and catalogEntryId must differ")
        public boolean hasDistinctIds() {
            return sourceCatalogEntryId == null
                    || !sourceCatalogEntryId.equals(catalogEntryId);
        }
    }

    record CatalogBindingTransferResult(
            @NotNull @NonNull List<@NotNull UUID> changedResolutionIds) {
        public CatalogBindingTransferResult {
            changedResolutionIds = List.copyOf(changedResolutionIds);
        }
    }

    @NonNull PageResult<ResolutionFindResult> findResolutions(
            @Nullable ResolutionQueryType type,
            @NotNull @NonNull PageQuery pageQuery);

    @NonNull BindingDecisionResult decideBinding(@NotNull @Valid @NonNull BindingDecisionCommand command);

    @NonNull ResolutionBindingDetailFindResult findResolutionBindings(@NotNull @NonNull UUID resolutionId);

    sealed interface ResolutionFindResult
            permits ArticleResolutionFindResult, SizeResolutionFindResult {
    }

    record ArticleResolutionFindResult(
            @NonNull String type,
            @NonNull UUID resolutionId,
            @NonNull BrandCode brandCode,
            @NonNull String resolutionText) implements ResolutionFindResult {
    }

    record SizeResolutionFindResult(
            @NonNull String type,
            @NonNull UUID resolutionId,
            @NonNull String resolutionText) implements ResolutionFindResult {
    }

    record BindingDecisionCommand(
            @NotNull @NonNull UUID resolutionId,
            @NotNull @NonNull UUID catalogBindingId,
            @NotNull @NonNull ResolutionStatus status) {

        @AssertTrue(message = "status must be RESOLVED or UNRESOLVED")
        public boolean isValidStatus() {
            return status == null
                    || status == ResolutionStatus.RESOLVED
                    || status == ResolutionStatus.UNRESOLVED;
        }
    }

    record BindingDecisionResult(
            @NotNull @NonNull List<@NotNull UUID> changedResolutionIds) {
        public BindingDecisionResult {
            changedResolutionIds = List.copyOf(changedResolutionIds);
        }
    }

    sealed interface ResolutionBindingDetailFindResult
            permits ArticleResolutionDetailFindResult,
            SizeResolutionDetailFindResult {
    }

    record ArticleResolutionDetailFindResult(
            @NonNull String type,
            @NonNull UUID resolutionId,
            @NonNull BrandCode brandCode,
            @NonNull String resolutionText,
            @NonNull List<ResolutionBindingFindResult> bindings
    ) implements ResolutionBindingDetailFindResult {
        public ArticleResolutionDetailFindResult {
            bindings = List.copyOf(bindings);
        }
    }

    record SizeResolutionDetailFindResult(
            @NonNull String type,
            @NonNull UUID resolutionId,
            @NonNull String resolutionText,
            @NonNull List<ResolutionBindingFindResult> bindings
    ) implements ResolutionBindingDetailFindResult {
        public SizeResolutionDetailFindResult {
            bindings = List.copyOf(bindings);
        }
    }

    record ResolutionBindingFindResult(
            @NonNull UUID catalogBindingId,
            @NonNull String binding,
            @NonNull UUID catalogEntryId,
            @NonNull ResolutionStatus status
    ) {
    }

    @NonNull PageResult<ResolutionGroupSummaryResult> findResolutionGroups(
            @Nullable ResolutionQueryType type,
            @Nullable ResolutionGroupStatus status,
            @NotNull @NonNull PageQuery pageQuery);

    @NonNull ResolutionGroupDetailResult findResolutionGroup(@NotNull @NonNull UUID resolutionGroupId);

    sealed interface ResolutionGroupSummaryResult
            permits ArticleResolutionGroupSummaryResult,
            SizeResolutionGroupSummaryResult {
    }

    record ArticleResolutionGroupSummaryResult(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @NonNull BrandCode brandCode,
            @NonNull ResolutionGroupStatus status)
            implements ResolutionGroupSummaryResult {
    }

    record SizeResolutionGroupSummaryResult(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @NonNull ResolutionGroupStatus status)
            implements ResolutionGroupSummaryResult {
    }

    sealed interface ResolutionGroupDetailResult
            permits ArticleResolutionGroupDetailResult,
            SizeResolutionGroupDetailResult {
    }

    record ResolutionGroupBindingResult(
            @NonNull UUID resolutionId,
            @NonNull UUID catalogBindingId,
            @NonNull UUID catalogEntryId,
            @NonNull String binding,
            @Nullable String resolutionText,
            @NonNull ResolutionStatus status) {
    }

    record ArticleResolutionGroupDetailResult(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @NonNull BrandCode brandCode,
            @NonNull ResolutionGroupStatus status,
            @NonNull List<ResolutionGroupBindingResult> bindings)
            implements ResolutionGroupDetailResult {
        public ArticleResolutionGroupDetailResult {
            bindings = List.copyOf(bindings);
        }
    }

    record SizeResolutionGroupDetailResult(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @NonNull ResolutionGroupStatus status,
            @NonNull List<ResolutionGroupBindingResult> bindings)
            implements ResolutionGroupDetailResult {
        public SizeResolutionGroupDetailResult {
            bindings = List.copyOf(bindings);
        }
    }
}
