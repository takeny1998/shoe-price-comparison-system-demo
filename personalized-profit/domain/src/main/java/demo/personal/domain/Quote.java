package demo.personal.domain;

public sealed interface Quote {
    QuoteRequest.Key key();

    record Calculated(QuoteRequest.Key key, long netCostWon, long profitWon) implements Quote {}

    record Rejected(QuoteRequest.Key key, String reason) implements Quote {}
}
