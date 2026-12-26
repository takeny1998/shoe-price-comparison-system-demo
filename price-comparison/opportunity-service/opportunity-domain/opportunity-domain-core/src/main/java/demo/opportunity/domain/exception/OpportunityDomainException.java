package demo.opportunity.domain.exception;

import demo.common.domain.exception.DomainException;

public class OpportunityDomainException extends DomainException {
    public OpportunityDomainException(final String message) {
        super(message);
    }

    public OpportunityDomainException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
