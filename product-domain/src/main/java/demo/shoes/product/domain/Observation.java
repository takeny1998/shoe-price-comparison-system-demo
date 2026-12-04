package demo.shoes.product.domain;

import java.time.Instant;
import java.util.Currency;

public record Observation(String eventId, Listing listing, long amount, Currency currency,
                          Instant observedAt, long sourceSequence) {
    public enum TradeSide { BUY, SELL }
    public record Listing(String market, String listing, String variant, TradeSide side) {}

    public String id() {
        return "OBS-" + eventId;
    }

    public boolean follows(Observation current) {
        return sourceSequence > current.sourceSequence;
    }
}
