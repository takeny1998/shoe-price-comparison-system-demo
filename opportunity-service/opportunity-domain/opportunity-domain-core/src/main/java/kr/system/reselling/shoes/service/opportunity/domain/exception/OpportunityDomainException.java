package kr.system.reselling.shoes.service.opportunity.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;

public class OpportunityDomainException extends DomainException {

    public OpportunityDomainException(final @NonNull String message) {
        super(message);
    }

    public OpportunityDomainException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
