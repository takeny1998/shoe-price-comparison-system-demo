package demo.shoes.opportunity.application;

import demo.shoes.opportunity.application.port.OpportunityQuery;
import demo.shoes.opportunity.application.port.OpportunityCommands;
import demo.shoes.opportunity.application.port.OpportunityRepository;
import demo.shoes.opportunity.domain.OpportunitySnapshot;
import demo.shoes.opportunity.domain.MarketQuote;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class OpportunityService implements OpportunityCommands, OpportunityQuery, OpportunityQuery.StagingInspection {
    private final OpportunityRepository quotes;
    private final Clock clock;
    private final Duration lifetime;

    public OpportunityService(OpportunityRepository quotes, Clock clock, Duration lifetime) {
        this.quotes = quotes;
        this.clock = clock;
        this.lifetime = lifetime;
    }

    @Override
    public Change stageMarketPrice(Stage command) {
        var previous = quotes.findStableMarketQuote(command.slot())
                .map(quote -> new OwnedPrice(quote.price(), quote.updatedByPublicationId()));
        var quote = MarketQuote.stage(command.slot(), command.amount(), command.currency(), command.observationId(),
                command.observedAt(), lifetime, command.publicationId());
        quotes.saveMarketQuote(quote);
        return new Change(command.slot(), command.publicationId(), previous);
    }

    @Override
    public boolean restoreIfOwned(Change change) {
        var current = quotes.findMarketQuote(change.slot());
        if (current.isEmpty() || !current.get().isOwnedBy(change.publicationId())) {
            return false;
        }
        if (change.previous().isPresent()) {
            var previous = change.previous().get();
            quotes.saveMarketQuote(new MarketQuote(previous.price(), previous.publicationId()));
        } else {
            quotes.removeMarketQuote(change.slot());
        }
        return true;
    }

    @Override
    public Optional<ReleaseDraft> prepareRelease(Change change, Predicate<String> stillMappedToScope) {
        var scope = change.slot().scope();
        return quotes.findMarketQuote(change.slot()).filter(quote -> quote.isOwnedBy(change.publicationId()))
                .map(quote -> new ReleaseDraft(scope, change.slot(), new OpportunitySnapshot(quotes.currentForScope(scope)
                        .stream().map(MarketQuote::price)
                        .filter(price -> price.isValidAt(clock.instant()) && stillMappedToScope.test(price.observationId()))
                        .toList()).evaluate()));
    }

    @Override
    public Result findOpportunity(Scope scope) {
        var published = quotes.findPublished(scope);
        var prices = published.map(draft -> draft.atRelease().prices()).orElse(List.of());
        return new Result(scope, published.isPresent(), new OpportunitySnapshot(prices).at(clock.instant()).evaluate());
    }

    @Override
    public Optional<OwnedPrice> currentMarketPrice(Slot slot) {
        return quotes.findMarketQuote(slot).map(quote -> new OwnedPrice(quote.price(), quote.updatedByPublicationId()));
    }
}
