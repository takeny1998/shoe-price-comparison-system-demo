package demo.opportunity.application.ports.input.message.listener;

import jakarta.validation.constraints.AssertTrue;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

public interface OpportunityMessageListener {
    void createContribution(ContributionRequest request);

    void cancelContribution(CancellationRequest request);

    void releaseProfits(ReleaseRequest request);

    @Builder
    record ContributionRequest(UUID flowId, UUID sagaId, ReplacementId integrationId, ProductId productId,
                               long revision, String marketCode, ItemId entryId, TradeType tradeType,
                               Money price, Instant authorityAt, Instant validUntil) {
        @AssertTrue(message = "가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return price.isPositive();
        }
    }

    @Builder
    record CancellationRequest(UUID flowId, UUID sagaId, ReplacementId integrationId) {}

    @Builder
    record ReleaseRequest(UUID flowId, UUID sagaId, ReplacementId integrationId) {}
}
