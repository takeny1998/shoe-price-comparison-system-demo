package demo.market.domain.exception;

import demo.common.domain.exception.DomainException;

public class MarketDomainException extends DomainException {
    public MarketDomainException(final String message) {
        super(message);
    }

    public MarketDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
