package demo.product.application.ports.input;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import jakarta.validation.constraints.AssertTrue;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ProductApplicationService {
    CollectionReceipt collect(CollectionCommand command);

    Optional<ObservationResult> findObservation(ObservationId id);

    record CollectionCommand(UUID flowId, ObservationId observationId, ProductMarketId market,
                             TradeType tradeType, Money price, Instant observedAt, Instant validUntil) {
        @AssertTrue(message = "관측 가격은 양수여야 합니다.")
        public boolean isObservedPricePositive() {
            return price.isPositive();
        }

        @AssertTrue(message = "유효 시각은 관측 시각보다 늦어야 합니다.")
        public boolean isValidityPeriodOrdered() {
            return validUntil.isAfter(observedAt);
        }
    }

    record CollectionReceipt(ProductId productId, ObservationId observationId) {}

    record ObservationResult(ProductId productId, ObservationId observationId, Money price,
                             Instant observedAt, Instant validUntil, long revision, Optional<CatalogEntryId> catalogEntryId) {}
}
