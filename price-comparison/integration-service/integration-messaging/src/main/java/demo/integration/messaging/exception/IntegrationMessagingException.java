package demo.integration.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class IntegrationMessagingException extends MessageContractException {
    public IntegrationMessagingException(final String message) {
        super(message);
    }

    public IntegrationMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
