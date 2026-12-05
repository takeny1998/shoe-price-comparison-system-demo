package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionLine;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Contribution(ContributionId id, IntegrationId integrationId, ObservationId observationId,
                           ProductMarketId marketId, long revision, Instant authorityAt, Instant integratedAt,
                           Instant validUntil, List<ContributionLine> lines, List<OpportunityHistory> histories,
                           List<Profit> profits, ContributionStatus status, Instant releasedAt, Instant createdAt) {
    public Contribution {
        lines = List.copyOf(lines);
        histories = List.copyOf(histories);
        profits = List.copyOf(profits);
    }

    public Contribution initialize(Instant now) {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 기여입니다.");
        }
        return new Contribution(new ContributionId(UUID.randomUUID()), integrationId, observationId, marketId,
                revision, authorityAt, integratedAt, validUntil, lines, histories, profits, status, releasedAt, now);
    }

    public Contribution updateStatus(ContributionStatus next, List<OpportunityHistory> appliedHistories) {
        return new Contribution(id, integrationId, observationId, marketId, revision, authorityAt, integratedAt,
                validUntil, lines, appliedHistories, profits, next, releasedAt, createdAt);
    }

    public ContributionReleasedEvent releaseProfits(List<Profit> evaluated, Instant at) {
        var released = new Contribution(id, integrationId, observationId, marketId, revision, authorityAt, integratedAt,
                validUntil, lines, histories, profits, status, at, createdAt);
        return new ContributionReleasedEvent(released, List.copyOf(evaluated), at);
    }
}
