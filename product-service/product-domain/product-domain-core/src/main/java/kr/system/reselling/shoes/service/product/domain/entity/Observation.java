package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Getter
@SuperBuilder
public class Observation extends AggregateRoot<ObservationId> {

    private ProductId productId;
    private Instant observedAt;
    private Instant validUntil;
    private @Nullable Instant createdAt;
    private long revision;
    @Builder.Default
    private List<ObservationOption> options = List.of();

    public void initialize(final @NonNull Instant createdAt) {
        setId(new ObservationId(UUID.randomUUID()));
        this.createdAt = createdAt;
        revision = 1L;
        options = List.copyOf(options);
    }

    public boolean updateArticleVariants(
            final @NonNull Map<ObservationOptionId, Set<ArticleVariant>> resolvedVariants) {
        final Set<ObservationOptionId> optionIds = options.stream()
                .map(ObservationOption::getId)
                .collect(Collectors.toSet());
        if (!optionIds.equals(resolvedVariants.keySet())) {
            throw new ProductDomainException(
                    "ObservationOption ArticleVariant 입력 범위가 다릅니다.");
        }

        boolean stateChanged = false;
        boolean integrationChanged = false;
        for (final ObservationOption option : options) {
            final boolean changed = option.updateArticleVariants(
                    resolvedVariants.get(option.getId()));
            stateChanged |= changed;
            if (changed
                    && Boolean.TRUE.equals(option.getInStock())
                    && option.getCalculatedPrice() != null) {
                integrationChanged = true;
            }
        }
        if (integrationChanged) {
            revision++;
        }
        return stateChanged;
    }
}
