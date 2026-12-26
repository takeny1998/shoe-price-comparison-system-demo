package demo.opportunity.application.ports.input.message.listener;

import jakarta.validation.constraints.AssertTrue;
import org.jspecify.annotations.Nullable;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.CollectionId;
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
                               CollectionId observationId, long revision, String marketCode,
                               ItemId entryId, @Nullable Money sellingPrice, @Nullable Money buyingPrice, Instant authorityAt,
                               Instant integratedAt, Instant validUntil) {
        @AssertTrue(message = "매도 가격이나 매수 가격이 필요합니다.")
        public boolean isPricePresent() {
            return sellingPrice != null || buyingPrice != null;
        }

        @AssertTrue(message = "제공된 가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return (sellingPrice == null || sellingPrice.isPositive())
                    && (buyingPrice == null || buyingPrice.isPositive());
        }
    }

    @Builder
    record CancellationRequest(UUID flowId, UUID sagaId, ReplacementId integrationId) {}

    @Builder
    record ReleaseRequest(UUID flowId, UUID sagaId, ReplacementId integrationId) {}
}
