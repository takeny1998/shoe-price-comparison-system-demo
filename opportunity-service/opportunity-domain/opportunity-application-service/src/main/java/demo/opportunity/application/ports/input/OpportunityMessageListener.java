package demo.opportunity.application.ports.input;

import org.jspecify.annotations.Nullable;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public interface OpportunityMessageListener {
    void createContribution(ContributionRequest request);

    void cancelContribution(CancellationRequest request);

    void releaseProfits(ReleaseRequest request);

    record ContributionRequest(UUID flowId, UUID sagaId, IntegrationId integrationId, ProductId productId,
                               ObservationId observationId, long revision, ProductMarketId marketId,
                               CatalogEntryId entryId, @Nullable Money sellingPrice, @Nullable Money buyingPrice, Instant authorityAt,
                               Instant integratedAt, Instant validUntil) {
        public ContributionRequest {
            Objects.requireNonNull(sagaId);
            Objects.requireNonNull(integrationId);
            Objects.requireNonNull(productId);
            Objects.requireNonNull(observationId);
            Objects.requireNonNull(marketId);
            Objects.requireNonNull(entryId);
            Objects.requireNonNull(authorityAt);
            Objects.requireNonNull(integratedAt);
            Objects.requireNonNull(validUntil);
        }
    }

    record CancellationRequest(UUID flowId, UUID sagaId, IntegrationId integrationId) {}

    record ReleaseRequest(UUID flowId, UUID sagaId, IntegrationId integrationId) {}
}
