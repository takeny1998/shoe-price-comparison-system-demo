package demo.integration.application.ports.input;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface IntegrationMessageListener {
    void createIntegration(CreationRequest request);

    void onContributionCompleted(ContributionResponse response);

    void onContributionFailed(ContributionResponse response);

    void onContributionCancelled(ContributionResponse response);

    void onIntegrationApproved(ApprovalResponse response);

    void onIntegrationCancelled(ApprovalResponse response);

    void onIntegrationFailed(ApprovalResponse response);

    record CreationRequest(UUID flowId, ProductId productId, ObservationId observationId, long revision,
                           ProductMarketId market, TradeType tradeType, CatalogEntryId entryId,
                           Money price, Instant observedAt, Instant validUntil) {
        public CreationRequest {
            Objects.requireNonNull(flowId);
            Objects.requireNonNull(productId);
            Objects.requireNonNull(observationId);
            Objects.requireNonNull(market);
            Objects.requireNonNull(tradeType);
            Objects.requireNonNull(entryId);
            if (!Objects.requireNonNull(price).isPositive()) {
                throw new IllegalArgumentException("통합 회차의 관측 가격은 양수여야 합니다.");
            }
            Objects.requireNonNull(observedAt);
            Objects.requireNonNull(validUntil);
        }
    }

    record ContributionResponse(UUID sagaId, IntegrationId integrationId, UUID contributionId,
                                List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    record ApprovalResponse(UUID sagaId, IntegrationId integrationId, List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
