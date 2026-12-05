package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.time.Instant;
import java.util.UUID;

public record OpportunityHistory(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                 ObservationId observationId, ProductMarketId marketId, CatalogEntryId entryId,
                                 boolean active, Money maxSellingPrice, Money minBuyingPrice, Instant authorityAt,
                                 Instant integratedAt, Instant validUntil, Instant createdAt) {
    public static OpportunityHistory capture(Opportunity opportunity, Instant capturedAt) {
        return new OpportunityHistory(null, null, opportunity.id(), opportunity.observationId(), opportunity.marketId(),
                opportunity.entryId(), opportunity.isActive(), opportunity.maxSellingPrice(), opportunity.minBuyingPrice(),
                opportunity.authorityAt(), opportunity.integratedAt(), opportunity.validUntil(),
                opportunity.isActive() ? capturedAt : opportunity.invalidatedAt());
    }

    public OpportunityHistory initialize(ContributionId contribution) {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 시장 이력입니다.");
        }
        return new OpportunityHistory(new OpportunityHistoryId(UUID.randomUUID()), contribution, opportunityId,
                observationId, marketId, entryId, active, maxSellingPrice, minBuyingPrice, authorityAt, integratedAt,
                validUntil, createdAt);
    }
}
