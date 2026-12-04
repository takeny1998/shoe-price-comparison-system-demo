package demo.shoes.opportunity.application.port;

import demo.shoes.opportunity.application.port.OpportunityCommands.ReleaseDraft;
import demo.shoes.opportunity.domain.MarketQuote;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;

import java.util.Optional;

public interface OpportunityRepository {
    Optional<MarketQuote> findMarketQuote(Slot slot);
    java.util.List<MarketQuote> currentForScope(Scope scope);
    Optional<MarketQuote> findStableMarketQuote(Slot slot);
    void saveMarketQuote(MarketQuote quote);
    void removeMarketQuote(Slot slot);
    Optional<ReleaseDraft> findPublished(Scope scope);
}
