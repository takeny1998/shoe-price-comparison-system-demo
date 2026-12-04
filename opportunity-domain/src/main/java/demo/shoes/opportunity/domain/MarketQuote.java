package demo.shoes.opportunity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Currency;

public record MarketQuote(Price price, String updatedByPublicationId) {
    public record Scope(String item, String variant) {}
    public enum Side { BUY, SELL }
    public record Slot(Scope scope, String market, Side side) {}
    public record Price(Slot slot, long amount, Currency currency, String observationId, Instant validUntil) {
        public boolean isValidAt(Instant time) {
            return time.isBefore(validUntil);
        }
    }

    public static MarketQuote stage(Slot slot, long amount, Currency currency, String observationId,
                                    Instant observedAt, Duration lifetime, String publicationId) {
        var price = new Price(slot, amount, currency, observationId, observedAt.plus(lifetime));
        return new MarketQuote(price, publicationId);
    }

    public boolean isOwnedBy(String publicationId) {
        return updatedByPublicationId.equals(publicationId);
    }
}
