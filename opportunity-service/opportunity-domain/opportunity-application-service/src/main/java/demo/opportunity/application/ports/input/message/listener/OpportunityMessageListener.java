package demo.opportunity.application.ports.input.message.listener;

import jakarta.validation.constraints.AssertTrue;
import org.jspecify.annotations.Nullable;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import java.time.Instant;
import java.util.UUID;

public interface OpportunityMessageListener {
    void createContribution(ContributionRequest request);

    void cancelContribution(CancellationRequest request);

    void releaseProfits(ReleaseRequest request);

    record ContributionRequest(UUID flowId, UUID sagaId, IntegrationId integrationId, ProductId productId,
                               ObservationId observationId, long revision, ProductMarketId marketId,
                               CatalogEntryId entryId, @Nullable Money sellingPrice, @Nullable Money buyingPrice, Instant authorityAt,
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

    record CancellationRequest(UUID flowId, UUID sagaId, IntegrationId integrationId) {}

    record ReleaseRequest(UUID flowId, UUID sagaId, IntegrationId integrationId) {}
}
