package demo.opportunity.application;

import demo.opportunity.domain.MarketBook.MarketQuote;
import demo.opportunity.domain.MarketBook.Status;

import java.util.Optional;

public interface OpportunityInput {
    enum ReleaseResult { COMMITTED, ALREADY_RELEASED, UNAVAILABLE, RETRY }

    Status contribute(String roundId, MarketQuote quote);
    Optional<Status> cancel(String roundId);
    ReleaseResult release(String roundId);
}
