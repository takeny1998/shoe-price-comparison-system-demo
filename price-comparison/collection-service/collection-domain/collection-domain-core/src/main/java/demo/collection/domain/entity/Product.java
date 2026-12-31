package demo.collection.domain.entity;

import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Accessors(fluent = true)
public final class Product extends BaseEntity<@Nullable ProductId> {
    @Getter
    private final ProductMarketId marketId;

    @Getter
    private final TradeType tradeType;

    @Getter
    private @Nullable CollectionId collectionId;

    @Getter
    private @Nullable Instant collectedAt;

    @Builder
    public Product(final @Nullable ProductId id, final ProductMarketId marketId, final TradeType tradeType,
                   final @Nullable CollectionId collectionId, final @Nullable Instant collectedAt) {
        super(id);
        this.marketId = marketId;
        this.tradeType = tradeType;
        this.collectionId = collectionId;
        this.collectedAt = collectedAt;
    }

    public void initialize() {
        setId(new ProductId(UUID.randomUUID()));
    }

    public ProductId productId() {
        final ProductId productId = id();
        if (productId == null) {
            throw new CollectionDomainException("초기화된 상품의 ID가 필요합니다.");
        }

        return productId;
    }

    public void requireSameMarket(final ProductMarketId requestedMarket, final TradeType requestedTrade) {
        if (!marketId.equals(requestedMarket) || tradeType != requestedTrade) {
            throw new CollectionDomainException("같은 수집 ID로 시장 상품이나 거래 방향을 변경할 수 없습니다.");
        }
    }

    public void updateCollection(final CollectionId id, final Instant time) {
        collectionId = id;
        collectedAt = time;
    }
}
