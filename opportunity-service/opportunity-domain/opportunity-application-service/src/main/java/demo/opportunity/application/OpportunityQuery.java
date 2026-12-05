package demo.opportunity.application;

import demo.opportunity.domain.MarketBook.Candidate;

import java.time.Clock;
import java.util.List;

public final class OpportunityQuery {
    @FunctionalInterface
    public interface ReleasedCandidates {
        List<Candidate> findByVariant(String variant);
    }

    private final ReleasedCandidates released;
    private final CatalogIdentityLookup catalog;
    private final Clock clock;

    public OpportunityQuery(ReleasedCandidates released, CatalogIdentityLookup catalog, Clock clock) {
        this.released = released;
        this.catalog = catalog;
        this.clock = clock;
    }

    public List<Candidate> find(String variant) {
        var at = clock.instant();
        return released.findByVariant(variant).stream()
                .filter(candidate -> candidate.buy().validAt(at) && candidate.sell().validAt(at))
                .filter(candidate -> candidate.buy().matchesIdentity(catalog.find(candidate.buy().listing()).orElse(null))
                        && candidate.sell().matchesIdentity(catalog.find(candidate.sell().listing()).orElse(null)))
                .toList();
    }
}
