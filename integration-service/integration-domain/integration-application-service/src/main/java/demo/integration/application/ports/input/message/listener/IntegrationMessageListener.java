package demo.integration.application.ports.input.message.listener;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import jakarta.validation.constraints.AssertTrue;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

public interface IntegrationMessageListener {
    void createIntegration(CreationRequest request);

    void onContributionCompleted(ContributionResponse response);

    void onContributionFailed(ContributionResponse response);

    void onContributionCancelled(ContributionResponse response);

    void onIntegrationApproved(ApprovalResponse response);

    void onIntegrationCancelled(ApprovalResponse response);

    void onIntegrationFailed(ApprovalResponse response);

    @Builder
    record CreationRequest(UUID flowId, ProductId productId, ObservationId observationId, long revision,
                           ProductMarketId market, TradeType tradeType, CatalogEntryId entryId,
                           Money price, Instant observedAt, Instant validUntil) {
        @AssertTrue(message = "통합 회차의 관측 가격은 양수여야 합니다.")
        public boolean isObservedPricePositive() {
            return price.isPositive();
        }
    }

    @Builder
    record ContributionResponse(UUID sagaId, IntegrationId integrationId, UUID contributionId,
                                ContributionStatus contributionStatus, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    record ApprovalResponse(UUID sagaId, IntegrationId integrationId,
                            IntegrationApprovalStatus acceptanceStatus, List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
