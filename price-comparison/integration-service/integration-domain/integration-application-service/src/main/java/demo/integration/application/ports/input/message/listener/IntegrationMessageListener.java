package demo.integration.application.ports.input.message.listener;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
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
    record CreationRequest(UUID flowId, ProductId productId, CollectionId observationId, long revision,
                           String marketCode, TradeType tradeType, ItemId entryId,
                           Money price, Instant observedAt, Instant validUntil) {
        @AssertTrue(message = "통합 회차의 관측 가격은 양수여야 합니다.")
        public boolean isObservedPricePositive() {
            return price.isPositive();
        }
    }

    @Builder
    record ContributionResponse(UUID sagaId, ReplacementId integrationId, UUID contributionId,
                                ContributionStatus contributionStatus, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    record ApprovalResponse(UUID sagaId, ReplacementId integrationId,
                            ReplacementApprovalStatus acceptanceStatus, List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
