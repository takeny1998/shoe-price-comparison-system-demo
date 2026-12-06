package demo.product.application.ports.input;

import org.jspecify.annotations.Nullable;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface ProductApplicationService {
    CollectionReceipt collect(CollectionCommand command);

    Optional<ObservationResult> findObservation(ObservationId id);

    record CollectionCommand(UUID flowId, ObservationId observationId, ProductMarketId market,
                             TradeType tradeType, Money price, Instant observedAt, Instant validUntil) {
        public CollectionCommand {
            Objects.requireNonNull(flowId);
            Objects.requireNonNull(observationId);
            Objects.requireNonNull(market);
            Objects.requireNonNull(tradeType);
            Objects.requireNonNull(price);
            Objects.requireNonNull(observedAt);
            if (!Objects.requireNonNull(validUntil).isAfter(observedAt) || !price.isPositive()) {
                throw new IllegalArgumentException("관측 가격은 양수여야 하고 유효 시각은 관측 시각보다 늦어야 합니다.");
            }
        }
    }

    record CollectionReceipt(ProductId productId, ObservationId observationId) {}

    record ObservationResult(ProductId productId, ObservationId observationId, Money price,
                             Instant observedAt, Instant validUntil, long revision, @Nullable CatalogEntryId catalogEntryId) {}
}
