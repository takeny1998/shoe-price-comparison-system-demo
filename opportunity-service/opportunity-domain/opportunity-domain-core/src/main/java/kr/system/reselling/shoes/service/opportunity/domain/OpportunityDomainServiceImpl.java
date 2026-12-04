package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.entity.OpportunityHistory;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ListIterator;
import java.util.stream.Stream;

public class OpportunityDomainServiceImpl implements OpportunityDomainService {

    @Override
    public @NonNull ContributionReleasedEvent releaseProfits(
            final @NonNull Contribution contribution,
            final @NonNull List<ArticleVariant> variants,
            final @NonNull List<Opportunity> opportunities,
            final @NonNull Instant evaluatedAt) {
        final List<Profit> result = new ArrayList<>();
        for (final ArticleVariant variant : variants.stream().distinct().toList()) {
            final List<Opportunity> effective = opportunities.stream()
                    .filter(opportunity -> variant.equals(opportunity.getArticleVariant()))
                    .filter(opportunity -> isEffective(opportunity, evaluatedAt))
                    .toList();
            for (final Opportunity selling : effective) {
                final Money sellingPrice = selling.getMaxSellingPrice();
                if (sellingPrice == null) continue;
                for (final Opportunity buying : effective) {
                    final Money buyingPrice = buying.getMinBuyingPrice();
                    if (buyingPrice == null) continue;
                    final Money amount = Money.subtract(sellingPrice, buyingPrice);
                    if (!amount.isGreaterThan(Money.ZERO)) continue;
                    final Profit profit = Profit.create(selling, buying, sellingPrice, buyingPrice, amount, evaluatedAt);
                    final ListIterator<Profit> iterator = result.listIterator();
                    boolean replaced = false;
                    while (iterator.hasNext()) {
                        final Profit previous = iterator.next();
                        if (variant.equals(previous.getArticleVariant())
                                && selling.getMarketId().equals(previous.getSellingMarketId())
                                && buying.getMarketId().equals(previous.getBuyingMarketId())) {
                            iterator.set(profit);
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced) result.add(profit);
                }
            }
        }
        return contribution.releaseProfits(result, evaluatedAt);
    }

    @Override
    public void applyContribution(final @NonNull Contribution contribution,
                                  final @NonNull List<Opportunity> opportunities,
                                  final @NonNull Instant createdAt) {
        final Map<ArticleVariant, ContributionLine> linesByVariant = new LinkedHashMap<>();
        for (final ContributionLine line : contribution.getLines()) {
            linesByVariant.merge(line.articleVariant(), line,
                    (previous, next) -> ContributionLine.builder()
                            .articleVariant(next.articleVariant())
                            .sellingPrice(Money.max(
                                    previous.sellingPrice(), next.sellingPrice()))
                            .buyingPrice(Money.min(
                                    previous.buyingPrice(), next.buyingPrice()))
                            .authorityAt(next.authorityAt())
                            .validUntil(next.validUntil())
                            .build());
        }

        final List<Opportunity> marketOpportunities = opportunities.stream()
                .filter(opportunity -> Objects.equals(opportunity.getMarketId(), contribution.getMarketId()))
                .toList();
        final List<Opportunity> toApply = marketOpportunities.stream()
                .filter(opportunity -> linesByVariant.containsKey(opportunity.getArticleVariant()))
                .filter(opportunity -> !opportunity.matches(contribution.getObservationId(),
                        linesByVariant.get(opportunity.getArticleVariant())))
                .toList();
        final List<Opportunity> toDeactivate = marketOpportunities.stream()
                .filter(Opportunity::isActive)
                .filter(opportunity -> !linesByVariant.containsKey(opportunity.getArticleVariant()))
                .toList();
        final List<Opportunity> changed = Stream.concat(
                toApply.stream(), toDeactivate.stream()).toList();
        final List<OpportunityHistory> histories = new ArrayList<>();
        for (final Opportunity current : changed) {
            histories.add(OpportunityHistory.capture(current, contribution.getId(), createdAt));
        }
        contribution.bindHistories(histories);

        for (final Opportunity opportunity : toApply) {
            opportunity.apply(
                    contribution.getObservationId(),
                    contribution.getIntegratedAt(),
                    linesByVariant.get(opportunity.getArticleVariant()));
        }
        for (final Opportunity opportunity : toDeactivate) {
            opportunity.deactivate(
                    contribution.getObservationId(),
                    contribution.getAuthorityAt(),
                    contribution.getIntegratedAt(),
                    contribution.getValidUntil(),
                    createdAt);
        }
    }

    private boolean isEffective(final @NonNull Opportunity opportunity, final @NonNull Instant createdAt) {
        return opportunity.isActive()
                && opportunity.getValidUntil().isAfter(createdAt);
    }

}
