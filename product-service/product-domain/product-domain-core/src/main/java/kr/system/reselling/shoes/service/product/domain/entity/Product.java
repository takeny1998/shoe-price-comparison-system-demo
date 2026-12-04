package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Getter
@SuperBuilder
public class Product extends AggregateRoot<ProductId> {

    private ProductMarketId marketId;
    private TradeType tradeType;
    private BrandCode brandCode;
    private @Nullable ObservationId currentObservationId;
    @Builder.Default
    private List<ProductOption> options = List.of();

    public void initialize() {
        setId(new ProductId(UUID.randomUUID()));
    }

    public void changeCurrentObservation(
            final @NonNull ObservationId observationId,
            final @NonNull BrandCode brandCode,
            final @NonNull List<ProductOption> options) {
        currentObservationId = observationId;
        this.brandCode = brandCode;
        this.options = List.copyOf(options);
    }

    public boolean isCurrent(final @NonNull ObservationId observationId) {
        return Objects.equals(currentObservationId, observationId);
    }

    public void updateArticleVariants(
            final @NonNull Map<ObservationOptionId, Set<ArticleVariant>> variants) {
        options = options.stream()
                .map(option -> new ProductOption(
                        option.observationOptionId(),
                        variants.get(option.observationOptionId()),
                        option.basePrice(),
                        option.promotionIds()))
                .toList();
    }
}
