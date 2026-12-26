package demo.market.domain.exception;

import demo.common.domain.exception.DomainException;

public class MarketNotFoundException extends DomainException {
    public MarketNotFoundException(final String message) {
        super(message);
    }

    public MarketNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
