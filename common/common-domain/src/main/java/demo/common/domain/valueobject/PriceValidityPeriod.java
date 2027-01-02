package demo.common.domain.valueobject;

import demo.common.domain.exception.InvalidPricePeriodException;

import java.time.Instant;

public record PriceValidityPeriod(Instant collectedAt, Instant validUntil) {
    public PriceValidityPeriod {
        if (!collectedAt.isBefore(validUntil)) {
            throw new InvalidPricePeriodException();
        }
    }

    public boolean isExpiredAt(final Instant now) {
        return !now.isBefore(validUntil);
    }
}
