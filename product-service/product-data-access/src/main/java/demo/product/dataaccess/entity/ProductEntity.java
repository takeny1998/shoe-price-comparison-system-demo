package demo.product.dataaccess.entity;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ProductEntity(
        ProductId id,
        ProductMarketId market,
        TradeType tradeType,
        Optional<ObservationId> currentObservationId) {}
