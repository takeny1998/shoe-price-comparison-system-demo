package demo.shoes.opportunity.application.port;

import demo.shoes.opportunity.application.port.OpportunityCommands.OwnedPrice;
import demo.shoes.opportunity.domain.OpportunitySnapshot.Evaluation;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;

import java.util.Optional;

public interface OpportunityQuery {
    record Result(Scope scope, boolean released, Evaluation evaluation) {}

    Result findOpportunity(Scope scope);
    interface StagingInspection {
        Optional<OwnedPrice> currentMarketPrice(Slot slot);
    }
}
