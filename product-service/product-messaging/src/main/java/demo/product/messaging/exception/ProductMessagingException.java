package demo.product.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class ProductMessagingException extends MessageContractException {
    public ProductMessagingException(final String message) {
        super(message);
    }

    public ProductMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
