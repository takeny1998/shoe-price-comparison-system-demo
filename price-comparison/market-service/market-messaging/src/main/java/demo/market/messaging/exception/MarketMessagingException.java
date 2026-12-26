package demo.market.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class MarketMessagingException extends MessageContractException {
    public MarketMessagingException(final String message) {
        super(message);
    }

    public MarketMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
