package kr.system.reselling.shoes.service.opportunity.domain.exception;

import org.jspecify.annotations.NonNull;

public class OpportunityApplicationException extends RuntimeException {
    public OpportunityApplicationException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
