package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.pricing.MarketPriceResult;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
public final class ProfitCalculationEvent extends DomainEvent<Product> {

    private final Product sellingProduct;
    private final ArticleVariant articleVariant;
    private final @Nullable MarketPriceResult buyingPriceResult;
    private final @Nullable Money sellingPrice;
    private final List<ObservationOptionId> sellingOptionIds;

    public ProfitCalculationEvent(
            final @NonNull Product buyingProduct,
            final @NonNull Product sellingProduct,
            final @NonNull ArticleVariant articleVariant,
            final @Nullable MarketPriceResult buyingPriceResult,
            final @Nullable Money sellingPrice,
            final @NonNull List<ObservationOptionId> sellingOptionIds,
            final @NonNull Instant createdAt,
            final @NonNull List<String> failureMessages) {
        super(buyingProduct, createdAt, failureMessages);
        this.sellingProduct = sellingProduct;
        this.articleVariant = articleVariant;
        this.buyingPriceResult = buyingPriceResult;
        this.sellingPrice = sellingPrice;
        this.sellingOptionIds = List.copyOf(sellingOptionIds);
    }

    public @NonNull Product getBuyingProduct() {
        return getAggregateRoot();
    }

    public @NonNull ProfitCalculationStatus getStatus() {
        return getFailureMessages().isEmpty()
                ? ProfitCalculationStatus.COMPLETED
                : ProfitCalculationStatus.FAILED;
    }

    public @Nullable Money getProfit() {
        if (getStatus() == ProfitCalculationStatus.FAILED) {
            return null;
        }
        return sellingPrice.subtract(buyingPriceResult.price());
    }
}
