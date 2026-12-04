package demo.opportunity.application;

import demo.opportunity.domain.MarketBook.Candidate;
import demo.opportunity.domain.MarketBook.MarketQuote;

import java.time.Clock;
import java.util.List;
import java.util.function.Predicate;

public final class OpportunityQuery {
    @FunctionalInterface
    public interface ReleasedCandidates {
        List<Candidate> findByVariant(String variant);
    }

    private final ReleasedCandidates released;
    private final Predicate<MarketQuote> isIdentified;
    private final Clock clock;

    public OpportunityQuery(ReleasedCandidates released, Predicate<MarketQuote> isIdentified, Clock clock) {
        this.released = released;
        this.isIdentified = isIdentified;
        this.clock = clock;
    }

    public List<Candidate> find(String variant) {
        var at = clock.instant();
        return released.findByVariant(variant).stream()
                .filter(candidate -> candidate.buy().validAt(at) && candidate.sell().validAt(at))
                .filter(candidate -> isIdentified.test(candidate.buy()) && isIdentified.test(candidate.sell()))
                .toList();
    }
}
