package demo.replacement.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class ReplacementMessagingException extends MessageContractException {
    public ReplacementMessagingException(final String message) {
        super(message);
    }

    public ReplacementMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
