package demo.opportunity.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class OpportunityMessagingException extends MessageContractException {
    public OpportunityMessagingException(final String message) {
        super(message);
    }

    public OpportunityMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
