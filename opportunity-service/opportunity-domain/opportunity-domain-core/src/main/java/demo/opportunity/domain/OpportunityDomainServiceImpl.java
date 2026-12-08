package demo.opportunity.domain;

import java.util.Optional;
import demo.opportunity.domain.entity.Opportunity.State;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class OpportunityDomainServiceImpl implements OpportunityDomainService {
    @Override
    public List<Opportunity> applyContribution(final Contribution contribution, final List<Opportunity> current,
                                               final Instant createdAt) {
        final ContributionLine line = contribution.line();
        final List<Opportunity> changed = current.stream()
                .filter(opportunity -> opportunity.marketId().equals(contribution.marketId()))
                .filter(opportunity -> opportunity.entryId().equals(line.catalogEntryId()) || opportunity.isActive())
                .toList();
        changed.forEach(Opportunity::initializeIdentityIfAbsent);
        contribution.bindHistories(changed.stream()
                .map(opportunity -> OpportunityHistory.capture(opportunity, contribution.contributionId(), createdAt)).toList());
        for (final Opportunity opportunity : changed) {
            if (opportunity.entryId().equals(line.catalogEntryId())) {
                opportunity.apply(contribution.integrationId(), line.productId(), contribution.observationId(),
                        contribution.integratedAt(), line);
            } else {
                opportunity.deactivate(contribution.integrationId(), contribution.productId(), contribution.observationId(),
                        contribution.authorityAt(), contribution.integratedAt(), contribution.validUntil(), createdAt);
            }
        }
        return changed;
    }

    @Override
    public ContributionReleasedEvent releaseProfits(final Contribution contribution,
            final List<CatalogEntryId> affectedEntries, final List<Opportunity> current, final Instant evaluatedAt) {
        final List<ActiveMarket> effective = current.stream()
                .filter(opportunity -> affectedEntries.contains(opportunity.entryId()))
                .flatMap(opportunity -> opportunity.activeState()
                        .filter(state -> state.validUntil().isAfter(evaluatedAt))
                        .map(state -> new ActiveMarket(opportunity, state)).stream())
                .toList();
        final List<Profit> profits = new ArrayList<>();
        for (final ActiveMarket selling : effective) {
            final Optional<Money> sellingPrice = selling.state().sellingPrice();
            if (sellingPrice.isEmpty()) {
                continue;
            }
            for (final ActiveMarket buying : effective) {
                final Optional<Money> buyingPrice = buying.state().buyingPrice();
                if (!buying.opportunity().entryId().equals(selling.opportunity().entryId()) || buyingPrice.isEmpty()) {
                    continue;
                }
                final Money amount = sellingPrice.get().subtract(buyingPrice.get());
                if (amount.isPositive()) {
                    profits.add(Profit.create(selling.opportunity(), buying.opportunity(), selling.state(), buying.state(),
                            sellingPrice.get(), buyingPrice.get(), amount, evaluatedAt));
                }
            }
        }
        return contribution.releaseProfits(profits, evaluatedAt);
    }
    private record ActiveMarket(Opportunity opportunity, State state) {}
}
