package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;

import java.time.Instant;
import java.util.List;

public final class OpportunityDataAccessMapper {
    public record LineSnapshot(CatalogEntryId entryId, Money sell, Money buy, Instant authorityAt, Instant validUntil) {}
    public record MarketSnapshot(OpportunityId id, ProductMarketId market, CatalogEntryId entryId, ObservationId observation,
                                 Money sell, Money buy, Instant authorityAt, Instant integratedAt, Instant validUntil,
                                 Instant invalidatedAt) {}
    public record HistorySnapshot(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                   ObservationId observation, ProductMarketId market, CatalogEntryId entryId, boolean active,
                                   Money sell, Money buy, Instant authorityAt, Instant integratedAt, Instant validUntil,
                                   Instant createdAt) {}
    public record ProfitSnapshot(ProfitId id, ContributionId contributionId, CatalogEntryId entryId, ProductMarketId selling,
                                 ProductMarketId buying, ObservationId sellingObservation, ObservationId buyingObservation,
                                 Money sellingPrice, Money buyingPrice, Money amount, Instant createdAt) {}
    public record ContributionSnapshot(ContributionId id, IntegrationId integrationId, ObservationId observationId,
                                       ProductMarketId marketId, long revision, Instant authorityAt, Instant integratedAt,
                                       Instant validUntil, List<LineSnapshot> lines, List<HistorySnapshot> histories,
                                       List<ProfitSnapshot> profits, ContributionStatus status, Instant releasedAt,
                                       Instant createdAt) {
        public ContributionSnapshot {
            lines = List.copyOf(lines);
            histories = List.copyOf(histories);
            profits = List.copyOf(profits);
        }
    }

    public MarketSnapshot toSnapshot(Opportunity market) {
        return new MarketSnapshot(market.id(), market.marketId(), market.entryId(), market.observationId(),
                market.maxSellingPrice(), market.minBuyingPrice(), market.authorityAt(), market.integratedAt(),
                market.validUntil(), market.invalidatedAt());
    }

    public Opportunity toDomain(MarketSnapshot row) {
        return new Opportunity(row.id(), row.market(), row.entryId(), row.observation(), row.sell(), row.buy(),
                row.authorityAt(), row.integratedAt(), row.validUntil(), row.invalidatedAt());
    }

    public ContributionSnapshot toSnapshot(Contribution contribution, List<Profit> profits) {
        return new ContributionSnapshot(contribution.id(), contribution.integrationId(), contribution.observationId(),
                contribution.marketId(), contribution.revision(), contribution.authorityAt(), contribution.integratedAt(),
                contribution.validUntil(), contribution.lines().stream().map(line -> new LineSnapshot(line.entryId(),
                        line.sellingPrice(), line.buyingPrice(), line.authorityAt(), line.validUntil())).toList(),
                contribution.histories().stream().map(history -> new HistorySnapshot(history.id(), history.contributionId(),
                        history.opportunityId(), history.observationId(), history.marketId(), history.entryId(), history.active(),
                        history.maxSellingPrice(), history.minBuyingPrice(), history.authorityAt(), history.integratedAt(),
                        history.validUntil(), history.createdAt())).toList(), profits.stream().map(profit ->
                        new ProfitSnapshot(profit.id(), profit.contributionId(), profit.entryId(), profit.sellingMarketId(),
                                profit.buyingMarketId(), profit.sellingObservationId(), profit.buyingObservationId(),
                                profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt())).toList(),
                contribution.status(), contribution.releasedAt(), contribution.createdAt());
    }

    public Contribution toDomain(ContributionSnapshot row) {
        return new Contribution(row.id(), row.integrationId(), row.observationId(), row.marketId(), row.revision(),
                row.authorityAt(), row.integratedAt(), row.validUntil(), row.lines().stream().map(line ->
                        new ContributionLine(line.entryId(), line.sell(), line.buy(), line.authorityAt(), line.validUntil())).toList(),
                row.histories().stream().map(history -> new OpportunityHistory(history.id(), history.contributionId(),
                        history.opportunityId(), history.observation(), history.market(), history.entryId(), history.active(),
                        history.sell(), history.buy(), history.authorityAt(), history.integratedAt(), history.validUntil(),
                        history.createdAt())).toList(), row.profits().stream().map(profit -> new Profit(profit.id(),
                        profit.contributionId(), profit.entryId(), profit.selling(), profit.buying(),
                        profit.sellingObservation(), profit.buyingObservation(), profit.sellingPrice(), profit.buyingPrice(),
                        profit.amount(), profit.createdAt())).toList(), row.status(), row.releasedAt(), row.createdAt());
    }
}
