package demo.opportunity.domain.service;

import demo.common.domain.valueobject.Money;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.event.ContributionReleasedEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class OpportunityDomainServiceImpl implements OpportunityDomainService {
    @Override
    public List<OpportunityHistory> applyContribution(Contribution contribution, List<Opportunity> opportunities, Instant at) {
        var histories = new ArrayList<OpportunityHistory>();
        var line = contribution.lines().getFirst();
        for (var market : opportunities) {
            if (market.entryId().equals(line.entryId())) {
                if (!market.matches(contribution.observationId(), line)) {
                    histories.add(OpportunityHistory.capture(market).initialize(contribution.id()));
                    market.apply(contribution.observationId(), contribution.integratedAt(), line);
                }
            } else if (market.isActive()) {
                histories.add(OpportunityHistory.capture(market).initialize(contribution.id()));
                market.deactivate(contribution.observationId(), contribution.authorityAt(),
                        contribution.integratedAt(), contribution.validUntil(), at);
            }
        }
        return List.copyOf(histories);
    }

    @Override
    public ContributionReleasedEvent releaseProfits(Contribution contribution, List<Opportunity> eligible, Instant at) {
        var current = eligible.stream().filter(row -> row.isActive() && !row.authorityAt().isAfter(at)
                && row.validUntil().isAfter(at)).toList();
        var buys = current.stream().filter(row -> row.minBuyingPrice() != null).toList();
        var sells = current.stream().filter(row -> row.maxSellingPrice() != null).toList();
        var profits = new ArrayList<Profit>();
        for (var buy : buys) {
            for (var sell : sells) {
                if (!buy.entryId().equals(sell.entryId())) {
                    continue;
                }
                var amount = sell.maxSellingPrice().amount().subtract(buy.minBuyingPrice().amount());
                if (amount.signum() > 0) {
                    profits.add(Profit.create(contribution.id(), sell, buy, new Money(amount), at));
                }
            }
        }
        return contribution.releaseProfits(profits, at);
    }
}
