package demo.opportunity.domain.exception;

import demo.common.domain.exception.DomainException;

public class OpportunityNotFoundException extends DomainException {
    public OpportunityNotFoundException(final String message) {
        super(message);
    }

    public OpportunityNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
