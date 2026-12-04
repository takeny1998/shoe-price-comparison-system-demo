package demo.shoes.opportunity.application.port;

import demo.shoes.opportunity.domain.OpportunitySnapshot.Evaluation;
import demo.shoes.opportunity.domain.MarketQuote.Price;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;

import java.time.Instant;
import java.util.Currency;
import java.util.Optional;
import java.util.function.Predicate;

public interface OpportunityCommands {
    record Stage(Slot slot, long amount, Currency currency, String observationId,
                 Instant observedAt, String publicationId) {}
    record OwnedPrice(Price price, String publicationId) {}
    record Change(Slot slot, String publicationId, Optional<OwnedPrice> previous) {}
    record ReleaseDraft(Scope scope, Slot changedSlot, Evaluation atRelease) {}

    Change stageMarketPrice(Stage command);
    boolean restoreIfOwned(Change change);
    Optional<ReleaseDraft> prepareRelease(Change change, Predicate<String> stillMappedToScope);
}
