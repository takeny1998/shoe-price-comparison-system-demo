package demo.opportunity.domain.service;

import demo.common.domain.valueobject.Money;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.valueobject.ContributionLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class OpportunityDomainServiceImpl implements OpportunityDomainService {
    @Override
    public List<OpportunityHistory> applyContribution(Contribution contribution, List<Opportunity> opportunities, Instant at) {
        ArrayList<OpportunityHistory> histories = new ArrayList<OpportunityHistory>();
        ContributionLine line = contribution.lines().getFirst();
        for (Opportunity market : opportunities) {
            if (market.entryId().equals(line.entryId())) {
                if (!market.matches(contribution.observationId(), line)) {
                    histories.add(OpportunityHistory.capture(market, at).initialize(contribution.id()));
                    market.apply(contribution.observationId(), contribution.integratedAt(), line);
                }
            } else if (market.isActive()) {
                histories.add(OpportunityHistory.capture(market, at).initialize(contribution.id()));
                market.deactivate(contribution.observationId(), contribution.authorityAt(),
                        contribution.integratedAt(), contribution.validUntil(), at);
            }
        }
        return List.copyOf(histories);
    }

    @Override
    public ContributionReleasedEvent releaseProfits(Contribution contribution, List<Opportunity> eligible, Instant at) {
        List<Opportunity> current = eligible.stream().filter(row -> row.isActive() && !row.authorityAt().isAfter(at)
                && row.validUntil().isAfter(at)).toList();
        List<Opportunity> buys = current.stream().filter(row -> row.minBuyingPrice() != null).toList();
        List<Opportunity> sells = current.stream().filter(row -> row.maxSellingPrice() != null).toList();
        ArrayList<Profit> profits = new ArrayList<Profit>();
        for (Opportunity buy : buys) {
            for (Opportunity sell : sells) {
                if (!buy.entryId().equals(sell.entryId())) {
                    continue;
                }
                BigDecimal amount = sell.maxSellingPrice().amount().subtract(buy.minBuyingPrice().amount());
                if (amount.signum() > 0) {
                    profits.add(Profit.create(contribution.id(), sell, buy, new Money(amount), at));
                }
            }
        }
        return contribution.releaseProfits(profits, at);
    }
}
