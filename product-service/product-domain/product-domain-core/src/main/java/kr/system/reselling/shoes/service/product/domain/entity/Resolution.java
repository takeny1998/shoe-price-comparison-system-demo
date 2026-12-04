package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

@Getter
@SuperBuilder
public class Resolution extends AggregateRoot<ResolutionId> {

    private @NonNull BindingText resolutionText;

    private @Nullable ResolutionStatus status;

    private @NonNull ResolutionVariant variant;

    private long candidateCount;

    private long pendingCount;

    private long resolvedCount;

    private long unresolvedCount;

    public boolean matchesIdentity(final @NonNull Resolution candidate) {
        if (!resolutionText.equals(candidate.resolutionText)) {
            return false;
        }
        if (variant instanceof ResolutionVariant.Article left
                && candidate.variant instanceof ResolutionVariant.Article right) {
            return left.brandCode().equals(right.brandCode());
        }
        return variant instanceof ResolutionVariant.Size && candidate.variant instanceof ResolutionVariant.Size;
    }

    public @NonNull Set<ArticleVariant> resolveArticleVariants(final @NonNull Resolution size) {
        final ResolutionVariant.Article article = (ResolutionVariant.Article) variant;
        final ResolutionVariant.Size sizes = (ResolutionVariant.Size) size.variant;
        if (article.catalogEntryId() == null || sizes.catalogEntryIds().isEmpty()) {
            return Set.of();
        }
        return sizes.catalogEntryIds().stream()
                .map(sizeId -> new ArticleVariant(article.catalogEntryId().getValue(), sizeId.getValue()))
                .collect(Collectors.toUnmodifiableSet());
    }

    public void initialize() {
        if (getId() != null) {
            throw new ProductDomainException("이미 초기화된 Resolution입니다.");
        }
        setId(new ResolutionId(UUID.randomUUID()));
        status = null;
    }

    public @NonNull ProjectionChange applyCatalogProjection(
            final @NonNull ResolutionStatus nextStatus,
            final @NonNull ResolutionVariant nextVariant,
            final long nextCandidateCount,
            final long nextPendingCount,
            final long nextResolvedCount,
            final long nextUnresolvedCount) {
        if ((variant instanceof ResolutionVariant.Article)
                != (nextVariant instanceof ResolutionVariant.Article)) {
            throw new ProductDomainException("Resolution type 변경은 허용되지 않습니다.");
        }
        if (variant instanceof ResolutionVariant.Article current
                && nextVariant instanceof ResolutionVariant.Article incoming
                && !Objects.equals(current.brandCode(), incoming.brandCode())) {
            throw new ProductDomainException("Article Resolution 브랜드는 변경할 수 없습니다.");
        }
        final boolean statusChanged = !Objects.equals(status, nextStatus);
        final boolean targetChanged = mappingTargetChanged(nextVariant);
        final boolean initialPendingWithoutMapping = status == null
                && nextStatus == ResolutionStatus.PENDING && !targetChanged;
        final boolean changed = statusChanged
                || !sameVariant(variant, nextVariant)
                || candidateCount != nextCandidateCount
                || pendingCount != nextPendingCount
                || resolvedCount != nextResolvedCount
                || unresolvedCount != nextUnresolvedCount;
        if (!changed) {
            return new ProjectionChange(false, false);
        }
        status = nextStatus;
        variant = nextVariant;
        candidateCount = nextCandidateCount;
        pendingCount = nextPendingCount;
        resolvedCount = nextResolvedCount;
        unresolvedCount = nextUnresolvedCount;
        return new ProjectionChange(true, (statusChanged || targetChanged) && !initialPendingWithoutMapping);
    }

    private boolean mappingTargetChanged(final @NonNull ResolutionVariant next) {
        if (variant instanceof ResolutionVariant.Article currentArticle
                && next instanceof ResolutionVariant.Article nextArticle) {
            return !Objects.equals(currentArticle.catalogEntryId(), nextArticle.catalogEntryId());
        }
        if (variant instanceof ResolutionVariant.Size currentSize
                && next instanceof ResolutionVariant.Size nextSize) {
            return !currentSize.catalogEntryIds().equals(nextSize.catalogEntryIds());
        }
        return !Objects.equals(variant, next);
    }

    public record ProjectionChange(boolean changed, boolean reintegrationRequired) { }

    private static boolean sameVariant(
            final @NonNull ResolutionVariant current,
            final @NonNull ResolutionVariant next) {
        if (current instanceof ResolutionVariant.Article currentArticle
                && next instanceof ResolutionVariant.Article nextArticle) {
            return Objects.equals(currentArticle.brandCode(), nextArticle.brandCode())
                    && Objects.equals(currentArticle.catalogEntryId(), nextArticle.catalogEntryId());
        }
        if (current instanceof ResolutionVariant.Size currentSize
                && next instanceof ResolutionVariant.Size nextSize) {
            return currentSize.catalogEntryIds().equals(nextSize.catalogEntryIds());
        }
        return Objects.equals(current, next);
    }

}
