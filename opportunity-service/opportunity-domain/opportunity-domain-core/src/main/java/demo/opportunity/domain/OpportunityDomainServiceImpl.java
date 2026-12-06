package demo.opportunity.domain;

import java.util.Objects;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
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
        final List<Opportunity> candidates = new ArrayList<>(current);
        if (candidates.stream().noneMatch(opportunity -> opportunity.entryId().equals(line.catalogEntryId()))) {
            candidates.add(Opportunity.create(contribution.marketId(), line.catalogEntryId()));
        }
        final List<Opportunity> changed = candidates.stream()
                .filter(opportunity -> opportunity.entryId().equals(line.catalogEntryId()) || opportunity.isActive())
                .toList();
        contribution.bindHistories(changed.stream()
                .map(opportunity -> OpportunityHistory.capture(opportunity, contribution.id(), createdAt)).toList());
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
        final List<Opportunity> effective = current.stream()
                .filter(opportunity -> affectedEntries.contains(opportunity.entryId()))
                .filter(Opportunity::isActive)
                .filter(opportunity -> Objects.requireNonNull(opportunity.state().validUntil()).isAfter(evaluatedAt))
                .toList();
        final List<Profit> profits = new ArrayList<>();
        for (final Opportunity selling : effective) {
            final Money sellingPrice = selling.state().sellingPrice();
            if (sellingPrice == null) {
                continue;
            }
            for (final Opportunity buying : effective) {
                final Money buyingPrice = buying.state().buyingPrice();
                if (!buying.entryId().equals(selling.entryId()) || buyingPrice == null) {
                    continue;
                }
                final Money amount = sellingPrice.subtract(buyingPrice);
                if (amount.isPositive()) {
                    profits.add(Profit.create(selling, buying, sellingPrice, buyingPrice, amount, evaluatedAt));
                }
            }
        }
        return contribution.releaseProfits(profits, evaluatedAt);
    }
}
