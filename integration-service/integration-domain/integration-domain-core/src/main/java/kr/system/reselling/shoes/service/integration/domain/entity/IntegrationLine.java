package kr.system.reselling.shoes.service.integration.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationLineId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@SuperBuilder
public class IntegrationLine extends BaseEntity<IntegrationLineId> {

    private @NonNull ArticleVariant articleVariant;
    private @Nullable Money maxSellingPrice;
    private @Nullable Money minBuyingPrice;

    public void aggregate(final @Nullable Money sellingPrice, final @Nullable Money buyingPrice) {
        this.maxSellingPrice = Money.max(this.maxSellingPrice, sellingPrice);
        this.minBuyingPrice = Money.min(this.minBuyingPrice, buyingPrice);
    }

    public void initialize() {
        setId(new IntegrationLineId(UUID.randomUUID()));
    }

}
