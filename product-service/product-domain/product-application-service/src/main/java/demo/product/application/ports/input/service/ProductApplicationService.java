package demo.product.application.ports.input.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import jakarta.validation.constraints.AssertTrue;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

public interface ProductApplicationService {
    CollectionReceipt collect(CollectionCommand command);

    Optional<ObservationFindResult> findObservation(ObservationId id);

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

    @Builder
    record CollectionReceipt(ProductId productId, ObservationId observationId) {}

    @Builder
    record ObservationFindResult(ProductId productId, ObservationId observationId, Money price,
                             Instant observedAt, Instant validUntil, long revision, Optional<CatalogEntryId> catalogEntryId) {}
}
